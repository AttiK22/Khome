package com.kiptv.home.ui

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kiptv.home.R
import com.kiptv.home.design.KhButton
import com.kiptv.home.design.KhPage
import com.kiptv.home.design.KhText
import com.kiptv.home.design.KhType
import com.kiptv.home.design.LocalKhColors
import com.kiptv.home.shelf.TvProviderReader
import com.kiptv.home.system.HomeKeyService
import com.kiptv.home.system.HomeMode
import com.kiptv.home.system.HomeStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SetupStep { INTRO, SERVICE, NO_SERVICE, DONE, CONTENT }

/**
 * "Make KHome your Home", in the order that asks the least of the user:
 *  1. the system's own choice of default Home — enough where no stock Home outranks KHome;
 *  2. otherwise the accessibility service, after saying plainly what it does and does not do and
 *     getting a yes (Play's rule for accessibility services, and the right thing anyway).
 * It never asks to disable the TV's own Home: that road can leave a TV with no Home at all.
 */
@Composable
fun HomeSetup(
    /** Opened because the service was found switched off: straight to switching it back on, saying why. */
    serviceLost: Boolean,
    canReadListings: Boolean,
    onListingsAnswered: () -> Unit,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember {
        mutableStateOf(
            when {
                HomeStatus.mode(context) != HomeMode.NONE -> SetupStep.DONE
                serviceLost && com.kiptv.home.BuildConfig.HOME_SERVICE -> SetupStep.SERVICE
                else -> SetupStep.INTRO
            },
        )
    }
    val askListings = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onListingsAnswered()
        onFinished()
    }
    // The guide's last word, whichever way it went: the Top Shelf, if it has not been allowed yet.
    fun leave() {
        if (!canReadListings && step != SetupStep.CONTENT) step = SetupStep.CONTENT else onFinished()
    }
    var sentToSettings by remember { mutableStateOf(false) }
    var stillOff by remember { mutableStateOf(false) }

    fun lookAgain() {
        scope.launch {
            // The system needs a moment to settle a new default Home or a newly enabled service.
            repeat(6) {
                if (HomeStatus.mode(context) != HomeMode.NONE) { step = SetupStep.DONE; return@launch }
                delay(250)
            }
            // The system's choice was cancelled: the service is the other way in (not in the site APK: the guide stays).
            if (step == SetupStep.INTRO) { if (com.kiptv.home.BuildConfig.HOME_SERVICE) step = SetupStep.SERVICE } else if (sentToSettings) stillOff = true
        }
    }

    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { lookAgain() }

    // Back from the system's accessibility screen: see whether the service is on now.
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && step == SetupStep.SERVICE && sentToSettings) lookAgain()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    KhPage(onDismiss = onFinished) {
        val first = remember { FocusRequester() }
        LaunchedEffect(step) {
            repeat(10) {
                withFrameNanos { }
                if (runCatching { first.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        when (step) {
            SetupStep.INTRO -> {
                KhText(stringResource(R.string.setup_title), KhType.pageTitle, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                Paragraph(stringResource(R.string.setup_intro))
                Spacer(Modifier.height(28.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    KhButton(stringResource(R.string.setup_continue), modifier = Modifier.focusRequester(first), onClick = {
                        val request = roleRequestIntent(context)
                        when {
                            request != null -> runCatching { roleRequest.launch(request) }.onFailure { lookAgain() }
                            // No system choice to ask for: straight to what is true right now.
                            HomeStatus.mode(context) != HomeMode.NONE -> step = SetupStep.DONE
                            // No service in the site APK: say that the Home button stays with the TV here.
                            !com.kiptv.home.BuildConfig.HOME_SERVICE -> step = SetupStep.NO_SERVICE
                            else -> step = SetupStep.SERVICE
                        }
                    })
                    KhButton(stringResource(R.string.setup_not_now), onClick = { leave() })
                }
            }
            SetupStep.SERVICE -> {
                KhText(stringResource(if (serviceLost) R.string.home_lost_title else R.string.setup_service_title), KhType.pageTitle, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                Paragraph(stringResource(if (serviceLost) R.string.home_lost_text else R.string.setup_service_text))
                Spacer(Modifier.height(14.dp))
                Paragraph(stringResource(if (stillOff) R.string.setup_service_waiting else R.string.setup_service_how), dim = !stillOff)
                Spacer(Modifier.height(28.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    KhButton(stringResource(R.string.setup_service_accept), modifier = Modifier.focusRequester(first), onClick = {
                        sentToSettings = true
                        stillOff = false
                        HomeKeyService.returnToGuide = true
                        openAccessibilitySettings(context)
                    })
                    KhButton(stringResource(R.string.common_cancel), onClick = { leave() })
                }
            }
            SetupStep.NO_SERVICE -> {
                KhText(stringResource(R.string.setup_site_title), KhType.pageTitle, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                Paragraph(stringResource(R.string.setup_site_text))
                Spacer(Modifier.height(28.dp))
                KhButton(stringResource(R.string.setup_done_button), modifier = Modifier.focusRequester(first), onClick = { leave() })
            }
            SetupStep.DONE -> {
                KhText(stringResource(R.string.setup_done_title), KhType.pageTitle, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                Paragraph(stringResource(R.string.setup_done_text))
                Spacer(Modifier.height(28.dp))
                KhButton(stringResource(R.string.setup_done_button), modifier = Modifier.focusRequester(first), onClick = { leave() })
            }
            SetupStep.CONTENT -> {
                KhText(stringResource(R.string.setup_content_title), KhType.pageTitle, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                Paragraph(stringResource(R.string.setup_content_text))
                Spacer(Modifier.height(28.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    KhButton(stringResource(R.string.setup_content_allow), modifier = Modifier.focusRequester(first), onClick = {
                        runCatching { askListings.launch(TvProviderReader.PERMISSION) }.onFailure { onFinished() }
                    })
                    KhButton(stringResource(R.string.setup_not_now), onClick = onFinished)
                }
            }
        }
    }
}

@Composable
private fun Paragraph(text: String, dim: Boolean = false) {
    KhText(
        text,
        KhType.paragraph,
        Modifier.widthIn(max = 620.dp),
        color = if (dim) LocalKhColors.current.textDim else LocalKhColors.current.text,
        maxLines = 14,
        textAlign = TextAlign.Center,
    )
}

/** The system's "set as default Home" request — only where it has one, it would work, and KHome does not hold the role yet. */
private fun roleRequestIntent(context: Context): Intent? {
    if (Build.VERSION.SDK_INT < 29 || !HomeStatus.systemChoiceCanWork(context)) return null
    val roles = context.getSystemService(RoleManager::class.java) ?: return null
    if (!roles.isRoleAvailable(RoleManager.ROLE_HOME) || roles.isRoleHeld(RoleManager.ROLE_HOME)) return null
    return roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
}

fun openAccessibilitySettings(context: Context) {
    val flags = Intent.FLAG_ACTIVITY_NEW_TASK
    try {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(flags))
    } catch (_: Exception) {
        runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(flags)) }
    }
}
