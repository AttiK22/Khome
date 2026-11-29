package com.kiptv.home.update

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.kiptv.home.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private const val TAG = "KhomeUpdate"
private const val PREFS = "khome_update"
private const val PREF_LAST_CHECK = "last_check_at"
private const val PREF_SNOOZED = "snoozed_version_code"
private const val PREF_PENDING_AT = "pending_install_at"
private const val APK_MIME = "application/vnd.android.package-archive"
/** An update started longer ago than this is no longer one the user is waiting for: Khome does not pop up. */
private const val PENDING_MAX_AGE_MS = 10L * 60 * 1000

/**
 * The site APK updates itself (build type "site", kiptv.app): outside the Play nobody else does. It reads a static
 * manifest ([BuildConfig.UPDATE_MANIFEST_URL]), downloads the new APK, checks its SHA-256 and hands it to the
 * system installer, which installs it over this one (same package, same key). KIPTV's engine (android/core/update)
 * made smaller: a Home is restarted by the system after it is replaced, so there is no "being updated" notice and
 * no reopening of our own.
 *
 * Inert in every other build ([enabled] false: no request, no UI): the Play app and the development builds. The
 * permission and the installer's receiver are declared only in the site build's manifest (src/site).
 *
 * The install goes through a [PackageInstaller] session: the result comes back to [UpdateInstallReceiver] with the
 * system's reason when it fails. From Android 12, once Khome has installed itself one time, the next updates may go
 * through without the system's confirmation ([PackageInstaller.SessionParams.setRequireUserAction]).
 */
class UpdateManager(private val context: Context) {
    companion object {
        /** Was the update just installed started from Khome (and recently)? The mark is used once. */
        fun takePending(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val at = prefs.getLong(PREF_PENDING_AT, 0L)
            prefs.edit().remove(PREF_PENDING_AT).apply()
            val age = System.currentTimeMillis() - at
            return at > 0 && age in 0..PENDING_MAX_AGE_MS
        }
    }

    sealed interface State {
        data object Hidden : State
        data class Available(val manifest: UpdateManifest) : State
        data class Downloading(val manifest: UpdateManifest, val progress: Float) : State
        data class Verifying(val manifest: UpdateManifest) : State
        /** Downloaded and checked; the installer has not started yet (or was closed). */
        data class Ready(val manifest: UpdateManifest, val file: File) : State
        /** The TV does not let Khome install apps yet: its system screen is one button away. */
        data class NeedsPermission(val manifest: UpdateManifest, val file: File) : State
        /** Handed to the system: the confirmation, then the install. */
        data class Installing(val manifest: UpdateManifest, val file: File) : State
        /** The download did not work: download again. */
        data class Failed(val manifest: UpdateManifest) : State
        /** The system refused the APK: [reason] is its own message; the file stays, to try again. */
        data class InstallFailed(val manifest: UpdateManifest, val file: File, val reason: String) : State
    }

    val enabled: Boolean get() = BuildConfig.SITE

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs: SharedPreferences by lazy { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    private val _state = MutableStateFlow<State>(State.Hidden)
    val state: StateFlow<State> = _state

    /** The newest version out, when it is newer than this one (even after "Later"): the settings row reads it. */
    private val _latest = MutableStateFlow<UpdateManifest?>(null)
    val latest: StateFlow<UpdateManifest?> = _latest

    private val _checking = MutableStateFlow(false)
    val checking: StateFlow<Boolean> = _checking

    /** At least one look went through in this process: the row tells "up to date" from "never looked". */
    private val _checked = MutableStateFlow(false)
    val checked: StateFlow<Boolean> = _checked

    private var checkJob: Job? = null
    private var downloadJob: Job? = null
    private var installJob: Job? = null

    private val installedVersionCode: Int
        get() = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else @Suppress("DEPRECATION") info.versionCode
        }.getOrDefault(Int.MAX_VALUE)

    // ── Looking ───────────────────────────────────────────────────────────

    /** Every time the Home comes on screen: a request every 6 hours at most, silent when there is nothing. */
    fun onForeground() {
        if (!enabled) return
        (_state.value as? State.NeedsPermission)?.let { s ->
            // Back from the system screen with the switch on: the install goes on by itself.
            if (canRequestInstalls()) { install(s.manifest, s.file); return }
        }
        if (UpdatePolicy.isDue(prefs.getLong(PREF_LAST_CHECK, 0L), System.currentTimeMillis())) check(userInitiated = false)
    }

    /** From the settings row: always reads the manifest again, "Later" or not, and shows what it finds. */
    fun checkNow() {
        if (enabled) check(userInitiated = true)
    }

    private fun check(userInitiated: Boolean) {
        if (checkJob?.isActive == true) return
        checkJob = scope.launch {
            _checking.value = true
            try {
                val manifest = UpdatePolicy.parse(fetchText(BuildConfig.UPDATE_MANIFEST_URL), allowHttp = BuildConfig.UPDATE_ALLOW_HTTP)
                prefs.edit().putLong(PREF_LAST_CHECK, System.currentTimeMillis()).apply()
                _checked.value = true
                val installed = installedVersionCode
                if (!UpdatePolicy.isNewer(manifest, installed) || !UpdatePolicy.isInstallable(manifest, Build.VERSION.SDK_INT)) {
                    Log.i(TAG, "nothing to do: installed=$installed published=${manifest.versionCode}")
                    _latest.value = null
                    return@launch
                }
                Log.i(TAG, "update available: ${manifest.versionName} (${manifest.versionCode}) over $installed")
                _latest.value = manifest
                if (userInitiated || !UpdatePolicy.isSnoozed(manifest, prefs.getInt(PREF_SNOOZED, 0))) present(manifest)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // No network, site down, a broken file: no UI, next time.
                Log.w(TAG, "check failed: ${e.javaClass.simpleName}: ${e.message}")
            } finally {
                _checking.value = false
            }
        }
    }

    private fun present(manifest: UpdateManifest) {
        // Never over a download or an install already under way.
        if (_state.value is State.Hidden || _state.value is State.Available) {
            _state.value = readyFileFor(manifest)?.let { State.Ready(manifest, it) } ?: State.Available(manifest)
        }
    }

    /** From the settings row: the newest version found shows its notice again (after "Later" too). */
    fun offer() {
        val manifest = _latest.value ?: return
        if (_state.value !is State.Hidden) return
        // At once (the notice opens now), then, off the screen's thread, "already downloaded" if the file is there.
        _state.value = State.Available(manifest)
        scope.launch {
            val file = readyFileFor(manifest) ?: return@launch
            if ((_state.value as? State.Available)?.manifest == manifest) _state.value = State.Ready(manifest, file)
        }
    }

    /** The notice is waiting for the user (not something going on by itself). */
    fun needsUser(s: State = _state.value): Boolean =
        s is State.Available || s is State.Ready || s is State.NeedsPermission || s is State.Failed || s is State.InstallFailed

    /** "Later": the notice goes away for this version (the settings row still offers it). */
    fun later() {
        (_state.value as? State.Available)?.let { prefs.edit().putInt(PREF_SNOOZED, it.manifest.versionCode).apply() }
        close()
    }

    /** The notice closed in any other state: whatever was going on stops; the settings row offers it again. */
    fun close() {
        downloadJob?.cancel()
        installJob?.cancel()
        _state.value = State.Hidden
    }

    // ── Downloading ───────────────────────────────────────────────────────

    fun startDownload() {
        val manifest = (_state.value as? State.Available)?.manifest ?: (_state.value as? State.Failed)?.manifest ?: return
        if (downloadJob?.isActive == true) return
        downloadJob = scope.launch {
            try {
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                val target = File(dir, UpdatePolicy.localFileName(manifest))
                // Room: away with anything that is not this version.
                dir.listFiles()?.filter { it.name != target.name }?.forEach { it.delete() }
                if (!(target.exists() && sha256(target).equals(manifest.sha256, ignoreCase = true))) {
                    _state.value = State.Downloading(manifest, 0f)
                    downloadTo(manifest, target)
                    _state.value = State.Verifying(manifest)
                    if (!sha256(target).equals(manifest.sha256, ignoreCase = true)) {
                        Log.e(TAG, "sha256 mismatch for ${target.name}")
                        target.delete()
                        _state.value = State.Failed(manifest)
                        return@launch
                    }
                }
                withContext(Dispatchers.Main) { install(manifest, target) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "download failed: ${e.javaClass.simpleName}: ${e.message}")
                _state.value = State.Failed(manifest)
            }
        }
    }

    private suspend fun downloadTo(manifest: UpdateManifest, target: File) {
        val tmp = File(target.parentFile, target.name + ".part")
        val conn = (URL(manifest.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
        }
        try {
            if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: manifest.sizeBytes
            var read = 0L
            var shown = -1
            conn.inputStream.use { input ->
                FileOutputStream(tmp).use { out ->
                    val buffer = ByteArray(128 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        read += n
                        if (total > 0) {
                            val pct = (read * 100 / total).toInt()
                            if (pct != shown) { shown = pct; _state.value = State.Downloading(manifest, pct / 100f) }
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
        if (!tmp.renameTo(target)) throw IllegalStateException("rename failed")
    }

    /** A download already done for this version, and still the very file published (its SHA-256 checked again). */
    private fun readyFileFor(manifest: UpdateManifest): File? =
        File(File(context.cacheDir, "updates"), UpdatePolicy.localFileName(manifest))
            .takeIf { it.exists() && it.length() > 0 && sha256(it).equals(manifest.sha256, ignoreCase = true) }

    // ── Installing ────────────────────────────────────────────────────────

    /** "Install" (Ready, NeedsPermission, InstallFailed): the file to the installer again. */
    fun installReady() {
        when (val s = _state.value) {
            is State.Ready -> install(s.manifest, s.file)
            is State.NeedsPermission -> install(s.manifest, s.file)
            is State.InstallFailed -> install(s.manifest, s.file)
            else -> Unit
        }
    }

    private fun install(manifest: UpdateManifest, file: File) {
        if (!canRequestInstalls()) {
            _state.value = State.NeedsPermission(manifest, file)
            return
        }
        if (installJob?.isActive == true) return
        _state.value = State.Installing(manifest, file)
        installJob = scope.launch {
            try {
                installViaSession(file)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // No session (room, a maker's policy): the system installer's own screen, as apps did before.
                Log.w(TAG, "session install failed, falling back to the installer screen: ${e.javaClass.simpleName}: ${e.message}")
                withContext(Dispatchers.Main) { installViaViewIntent(manifest, file) }
            }
        }
    }

    private suspend fun installViaSession(file: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(file.length())
            // Android 12+: once Khome installed itself, the next updates need no confirmation (the system decides).
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                session.openWrite(file.name, 0, file.length()).use { out ->
                    file.inputStream().use { input ->
                        val buffer = ByteArray(128 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                        }
                    }
                    session.fsync(out)
                }
                val intent = Intent(context, UpdateInstallReceiver::class.java).setAction(UpdateInstallReceiver.ACTION)
                var flags = PendingIntent.FLAG_UPDATE_CURRENT
                if (Build.VERSION.SDK_INT >= 31) flags = flags or PendingIntent.FLAG_MUTABLE
                // The mark first: from the commit on, the system may close Khome at any moment.
                prefs.edit().putLong(PREF_PENDING_AT, System.currentTimeMillis()).apply()
                session.commit(PendingIntent.getBroadcast(context, sessionId, intent, flags).intentSender)
                Log.i(TAG, "session $sessionId committed (${file.length()} bytes)")
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(sessionId) }
            throw e
        }
    }

    /** The session's answers, from [UpdateInstallReceiver]. */
    fun onInstallStatus(status: Int, message: String?, confirm: Intent?) {
        val s = _state.value
        val (manifest, file) = when (s) {
            is State.Installing -> s.manifest to s.file
            is State.Ready -> s.manifest to s.file
            is State.InstallFailed -> s.manifest to s.file
            else -> { Log.w(TAG, "install status $status in state ${s::class.simpleName}, ignored"); return }
        }
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // The system's confirmation: opened by us, it does not open by itself from a receiver.
                if (confirm == null) { _state.value = State.InstallFailed(manifest, file, "no confirmation"); return }
                runCatching { context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    .onFailure { _state.value = State.InstallFailed(manifest, file, it.message ?: it.javaClass.simpleName) }
            }
            // Seldom seen: the system replaces this process with the new version (and restarts the Home).
            PackageInstaller.STATUS_SUCCESS -> _state.value = State.Hidden
            // Cancelled on the system's screen: the file stays, the notice offers it again.
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                prefs.edit().remove(PREF_PENDING_AT).apply()
                _state.value = State.Ready(manifest, file)
            }
            else -> {
                Log.e(TAG, "install failed: status=$status message=$message")
                prefs.edit().remove(PREF_PENDING_AT).apply()
                _state.value = State.InstallFailed(manifest, file, message?.takeIf { it.isNotBlank() } ?: "status $status")
            }
        }
    }

    private fun installViaViewIntent(manifest: UpdateManifest, file: File) {
        val uri = runCatching { androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.update", file) }.getOrNull()
        if (uri == null) { _state.value = State.InstallFailed(manifest, file, "no file provider"); return }
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, APK_MIME)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
            // The system installer takes the screen; cancelled, Khome is back with the file ready.
            _state.value = State.Ready(manifest, file)
        } catch (e: ActivityNotFoundException) {
            _state.value = State.InstallFailed(manifest, file, "no installer")
        }
    }

    private fun canRequestInstalls(): Boolean = context.packageManager.canRequestPackageInstalls()

    /** The TV's "Install unknown apps" screen for Khome. False when the system does not have it. */
    fun openInstallPermissionSettings(): Boolean {
        val intents = listOf(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES),
            Intent(Settings.ACTION_SECURITY_SETTINGS),
        )
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) == null) continue
            if (runCatching { context.startActivity(intent); true }.getOrDefault(false)) return true
        }
        return false
    }

    // ── Network, hash ─────────────────────────────────────────────────────

    private fun fetchText(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(128 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                md.update(buffer, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
