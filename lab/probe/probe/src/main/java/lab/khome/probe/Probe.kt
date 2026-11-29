package lab.khome.probe

import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.app.role.RoleManager
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.media.tv.TvInputManager
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import java.security.MessageDigest

const val TAG = "KHPROBE"
fun log(s: String) { Log.i(TAG, s) }

/** The fake Home. OK opens the system settings, so one can always get out. */
class HomeActivity : Activity() {
    private lateinit var text: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        text = TextView(this).apply { textSize = 40f; gravity = Gravity.CENTER; setBackgroundColor(0xFF200000.toInt()) }
        setContentView(text)
        log("HOME onCreate intent=${intent?.action} cats=${intent?.categories} flags=${Integer.toHexString(intent?.flags ?: 0)}")
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); log("HOME onNewIntent cats=${intent.categories}") }
    override fun onResume() { super.onResume(); text.text = "KH PROBE HOME\n${java.util.Date()}\nOK = Settings"; log("HOME onResume") }
    override fun onPause() { super.onPause(); log("HOME onPause") }
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        log("HOME key $keyCode")
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return true
        }
        if (keyCode == KeyEvent.KEYCODE_BACK) return true
        return super.onKeyDown(keyCode, event)
    }
}

class HomeKeyService : AccessibilityService() {
    private fun goHome(why: String) {
        startActivity(Intent(this, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
        log("A11Y started HomeActivity ($why)")
    }
    override fun onServiceConnected() {
        log("A11Y connected")
        // After a reboot the system shows its own Home first: put ours in front.
        if (getSharedPreferences("lab", Context.MODE_PRIVATE).getString("mode", "intercept") == "intercept") goHome("service connected")
    }
    /** Only the stock launcher's windows reach us (packageNames in the config): it came to the front without a Home press. */
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        log("A11Y window pkg=${event.packageName} class=${event.className}")
        if (getSharedPreferences("lab", Context.MODE_PRIVATE).getString("mode", "intercept") == "intercept") goHome("stock launcher in front")
    }
    override fun onInterrupt() {}
    override fun onKeyEvent(event: KeyEvent): Boolean {
        val mode = getSharedPreferences("lab", Context.MODE_PRIVATE).getString("mode", "intercept")
        log("A11Y key code=${event.keyCode} action=${event.action} repeat=${event.repeatCount} flags=0x${Integer.toHexString(event.flags)} held=${event.eventTime - event.downTime}ms src=0x${Integer.toHexString(event.source)} dev=${event.device?.name} mode=$mode")
        if (event.keyCode == KeyEvent.KEYCODE_HOME && mode == "intercept") {
            // Answer at once: the system waits about half a second for this method, then handles the key
            // itself (a real TV took 0.7 s inside startActivity and the stock Home opened on top of us).
            if (event.action == KeyEvent.ACTION_UP) {
                val t0 = android.os.SystemClock.uptimeMillis()
                android.os.Handler(mainLooper).post { goHome("home key, posted ${android.os.SystemClock.uptimeMillis() - t0}ms later") }
            }
            return true
        }
        return false
    }
}

class NotifService : NotificationListenerService() {
    override fun onListenerConnected() { log("NOTIF listener connected, active=${runCatching { activeNotifications.size }.getOrNull()}") }
    override fun onNotificationPosted(sbn: StatusBarNotification) { log("NOTIF posted ${sbn.packageName}") }
}

fun Context.certDigests(pkg: String): List<String> = runCatching {
    val sigs = if (Build.VERSION.SDK_INT >= 28) {
        val info = packageManager.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo!!
        if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
    } else {
        @Suppress("DEPRECATION") packageManager.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures
    }
    sigs!!.map { s -> MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) } }
}.getOrElse { listOf("ERR $it") }

/** Push side of the direct channel: accepts a shelf only from a caller signed like us. */
class InboxProvider : ContentProvider() {
    override fun onCreate() = true
    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val ctx = context!!
        val callers = ctx.packageManager.getPackagesForUid(Binder.getCallingUid()).orEmpty()
        val mine = ctx.certDigests(ctx.packageName).toSet()
        val ok = callers.any { ctx.certDigests(it).toSet().intersect(mine).isNotEmpty() }
        log("INBOX call method=$method from=${callers.toList()} sameSigner=$ok payload=${arg?.take(80)}")
        return Bundle().apply { putBoolean("accepted", ok) }
    }
    override fun query(u: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}

class ProbeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply { text = "KH probe"; textSize = 30f })
        run(intent)
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); run(intent) }

    private fun run(intent: Intent) {
        val cmd = intent.getStringExtra("cmd") ?: return
        log("CMD $cmd sdk=${Build.VERSION.SDK_INT} model=${Build.MODEL} brand=${Build.BRAND}")
        runCatching {
            when (cmd) {
                "read" -> readTvProvider()
                "perm" -> requestPermissions(arrayOf("android.permission.READ_TV_LISTINGS"), 7)
                "role" -> role()
                "homesettings" -> startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                "inputs" -> inputs()
                "shelf" -> shelf(intent.getStringExtra("uri") ?: "content://lab.khome.feeder.shelf/cards")
                "apps" -> apps()
                "usage" -> usage()
                "mode" -> { getSharedPreferences("lab", MODE_PRIVATE).edit().putString("mode", intent.getStringExtra("mode")).commit(); log("mode set") }
                "certs" -> log("CERT probe=${certDigests(packageName)} feeder=${certDigests("lab.khome.feeder")}")
                else -> log("unknown")
            }
        }.onFailure { log("CMD $cmd FAILED $it") }
        log("CMD $cmd done")
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, results: IntArray) {
        log("PERM result ${perms.toList()} -> ${results.toList()} (0=granted)")
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        log("RESULT req=$requestCode code=$resultCode (-1=OK)")
        if (Build.VERSION.SDK_INT >= 29) log("ROLE held now=${getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)}")
    }

    private fun role() {
        if (Build.VERSION.SDK_INT < 29) { log("ROLE api<29: no RoleManager"); return }
        val rm = getSystemService(RoleManager::class.java)
        log("ROLE available=${rm.isRoleAvailable(RoleManager.ROLE_HOME)} held=${rm.isRoleHeld(RoleManager.ROLE_HOME)}")
        startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), 9)
    }

    private fun perms() {
        for (p in listOf("android.permission.READ_TV_LISTINGS", "com.android.providers.tv.permission.READ_EPG_DATA",
            "com.android.providers.tv.permission.ACCESS_ALL_EPG_DATA", "com.android.providers.tv.permission.ACCESS_WATCHED_PROGRAMS",
            "lab.khome.permission.SHELF", "android.permission.QUERY_ALL_PACKAGES"))
            log("PERMCHECK $p = ${checkSelfPermission(p)} (0=granted)")
    }

    private fun readTvProvider() {
        perms()
        for (table in listOf("channel", "preview_program", "watch_next_program", "program", "recorded_program", "watched_program")) {
            val uri = Uri.parse("content://android.media.tv/$table")
            try {
                contentResolver.query(uri, null, null, null, null).use { c ->
                    if (c == null) { log("READ $table -> null cursor"); return@use }
                    val pkgIdx = c.getColumnIndex("package_name")
                    val byPkg = HashMap<String, Int>()
                    val samples = ArrayList<String>()
                    var imageUri: String? = null
                    while (c.moveToNext()) {
                        val pkg = if (pkgIdx >= 0) c.getString(pkgIdx) ?: "?" else "?"
                        byPkg[pkg] = (byPkg[pkg] ?: 0) + 1
                        if (samples.size < 40 && (byPkg[pkg] ?: 0) <= 2) {
                            fun col(n: String) = c.getColumnIndex(n).takeIf { it >= 0 }?.let { runCatching { c.getString(it) }.getOrNull() }
                            samples += "  [$pkg] id=${col("_id")} type=${col("type")} title=${col("title") ?: col("display_name")} " +
                                "browsable=${col("browsable")} art=${col("poster_art_uri")?.take(90)} intent=${col("intent_uri")?.take(110)} " +
                                "pos=${col("last_playback_position_millis")}/${col("duration_millis")} wnType=${col("watch_next_type")}"
                            if (imageUri == null && pkg != packageName) imageUri = col("poster_art_uri")
                        }
                    }
                    log("READ $table rows=${c.count} cols=${c.columnCount} byPackage=$byPkg")
                    samples.forEach(::log)
                    imageUri?.let { u ->
                        val r = runCatching { contentResolver.openInputStream(Uri.parse(u))?.use { it.readBytes().size } }
                        log("READ $table image $u -> ${r.getOrNull() ?: r.exceptionOrNull()}")
                    }
                }
            } catch (e: Exception) { log("READ $table EXCEPTION $e") }
        }
        // Channel logos live under channel/<id>/logo.
        runCatching {
            contentResolver.query(Uri.parse("content://android.media.tv/channel"), arrayOf("_id", "package_name"), null, null, null)?.use { c ->
                var n = 0
                while (c.moveToNext() && n < 3) {
                    if (c.getString(1) == packageName) continue
                    val u = Uri.parse("content://android.media.tv/channel/${c.getLong(0)}/logo")
                    val r = runCatching { contentResolver.openInputStream(u)?.use { it.readBytes().size } }
                    log("READ logo ${c.getString(1)} $u -> ${r.getOrNull() ?: r.exceptionOrNull()}"); n++
                }
            }
        }
    }

    private fun inputs() {
        val tim = getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
        if (tim == null) { log("INPUTS no TvInputManager"); return }
        val list = tim.tvInputList
        log("INPUTS count=${list.size}")
        for (i in list) log("  INPUT id=${i.id} type=${i.type} passthrough=${i.isPassthroughInput} label=${i.loadLabel(this)} " +
            "state=${runCatching { tim.getInputState(i.id) }.getOrNull()} hidden=${if (Build.VERSION.SDK_INT >= 24) i.isHidden(this) else null}")
    }

    private fun shelf(uri: String) {
        try {
            contentResolver.query(Uri.parse(uri), null, null, null, null).use { c ->
                log("SHELF $uri rows=${c?.count}")
                while (c != null && c.moveToNext()) log("  SHELF ${(0 until c.columnCount).joinToString { c.getColumnName(it) + "=" + c.getString(it) }}")
            }
        } catch (e: Exception) { log("SHELF $uri EXCEPTION $e") }
    }

    /** Recent apps: needs "usage access", a special permission the user grants by hand. */
    private fun usage() {
        val ops = getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        @Suppress("DEPRECATION")
        val mode = ops.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName)
        log("USAGE appop mode=$mode (0=allowed, 3=default)")
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
        val now = System.currentTimeMillis()
        val stats = usm.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, now - 86_400_000L, now)
        log("USAGE rows=${stats?.size}")
        stats.orEmpty().filter { it.lastTimeUsed > 0 }.sortedByDescending { it.lastTimeUsed }.take(8)
            .forEach { log("  USAGE ${it.packageName} last=${(now - it.lastTimeUsed) / 1000}s ago fg=${it.totalTimeInForeground / 1000}s") }
    }

    private fun apps() {
        val pm = packageManager
        for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_HOME)) {
            val list = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(cat), 0)
            log("APPS $cat count=${list.size}: ${list.joinToString { it.activityInfo.packageName }}")
        }
        log("APPS installed packages visible=${pm.getInstalledPackages(0).size}")
    }
}
