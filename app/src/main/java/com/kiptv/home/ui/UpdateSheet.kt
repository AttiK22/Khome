package com.kiptv.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiptv.home.R
import com.kiptv.home.design.Backdrop
import com.kiptv.home.design.KhButton
import com.kiptv.home.design.KhSheet
import com.kiptv.home.design.KhText
import com.kiptv.home.design.KhType
import com.kiptv.home.design.LocalKhColors
import com.kiptv.home.update.UpdateManager
import com.kiptv.home.update.UpdateManager.State

/**
 * The site APK's update, in a glass panel like the other ones (UpdateManager): what is new, the download, the
 * permission the TV may ask for, and what went wrong. Back closes it: "Later" for a version only offered, a stop for
 * anything under way (the settings row offers it again).
 */
@Composable
fun UpdateSheet(state: State, updates: UpdateManager, backdrop: Backdrop?, onDismiss: () -> Unit) {
    KhSheet(onDismiss = onDismiss, backdrop = backdrop, width = 340.dp) { first ->
        KhText(stringResource(if (state is State.NeedsPermission) R.string.update_permission_title else R.string.update_title), KhType.title.copy(fontSize = 19.sp), Modifier.padding(start = 6.dp))
        Spacer(Modifier.height(12.dp))
        val version = when (state) {
            is State.Available -> state.manifest.versionName
            is State.Downloading -> state.manifest.versionName
            is State.Verifying -> state.manifest.versionName
            is State.Ready -> state.manifest.versionName
            is State.NeedsPermission -> state.manifest.versionName
            is State.Installing -> state.manifest.versionName
            is State.Failed -> state.manifest.versionName
            is State.InstallFailed -> state.manifest.versionName
            State.Hidden -> ""
        }
        val text = when (state) {
            is State.Available -> stringResource(R.string.update_body, version)
            is State.Downloading -> stringResource(R.string.update_downloading, version)
            is State.Verifying -> stringResource(R.string.update_verifying)
            is State.Ready -> stringResource(R.string.update_ready_body)
            is State.NeedsPermission -> stringResource(R.string.update_permission_body)
            is State.Installing -> stringResource(R.string.update_installing, version)
            is State.Failed -> stringResource(R.string.update_failed_body)
            is State.InstallFailed -> stringResource(R.string.update_install_failed, state.reason)
            State.Hidden -> ""
        }
        KhText(text, KhType.paragraph, Modifier.padding(horizontal = 6.dp), maxLines = 8)
        if (state is State.Downloading) {
            Spacer(Modifier.height(12.dp))
            // The download's progress: a thin line that fills, like the system's own.
            Box(Modifier.padding(horizontal = 6.dp).fillMaxWidth().height(4.dp).background(Color(0x33FFFFFF), CircleShape)) {
                Box(Modifier.fillMaxWidth(state.progress.coerceIn(0f, 1f)).fillMaxHeight().background(LocalKhColors.current.text, CircleShape))
            }
        }
        Spacer(Modifier.height(16.dp))
        // The buttons change with the state: the focus goes to the new first one (the old one may be gone).
        androidx.compose.runtime.LaunchedEffect(state::class) {
            repeat(10) {
                androidx.compose.runtime.withFrameNanos { }
                if (runCatching { first.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        // One main button, the focus on it; the second one closes.
        when (state) {
            is State.Available -> {
                KhButton(stringResource(R.string.update_now), modifier = Modifier.focusRequester(first), onClick = { updates.startDownload() })
                Spacer(Modifier.height(8.dp))
                KhButton(stringResource(R.string.update_later), onClick = onDismiss)
            }
            is State.Ready, is State.InstallFailed -> {
                KhButton(stringResource(R.string.update_install), modifier = Modifier.focusRequester(first), onClick = { updates.installReady() })
                Spacer(Modifier.height(8.dp))
                KhButton(stringResource(R.string.update_later), onClick = onDismiss)
            }
            is State.NeedsPermission -> {
                KhButton(stringResource(R.string.update_open_settings), modifier = Modifier.focusRequester(first), onClick = { updates.openInstallPermissionSettings() })
                Spacer(Modifier.height(8.dp))
                KhButton(stringResource(R.string.common_cancel), onClick = onDismiss)
            }
            is State.Failed -> {
                KhButton(stringResource(R.string.common_retry), modifier = Modifier.focusRequester(first), onClick = { updates.startDownload() })
                Spacer(Modifier.height(8.dp))
                KhButton(stringResource(R.string.common_cancel), onClick = onDismiss)
            }
            // Downloading, checking, installing: nothing to choose but stopping.
            else -> KhButton(stringResource(R.string.common_cancel), modifier = Modifier.focusRequester(first), onClick = onDismiss)
        }
    }
}
