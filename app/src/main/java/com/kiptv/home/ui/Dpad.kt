package com.kiptv.home.ui

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import android.os.SystemClock
import android.view.SoundEffectConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import kotlinx.coroutines.launch

/**
 * OK on the remote: a press opens, a held press asks for the menu. Decided here from the raw
 * key events (the first repeat of a held key is the long press), so it behaves the same on
 * every remote and Compose version. Put it AFTER `focusable()`.
 */
fun Modifier.dpadClick(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    /** True while OK is held down on this element, false when it lets go: for a "pressed" look. */
    onPressed: ((Boolean) -> Unit)? = null,
): Modifier = composed {
    var longFired by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf(false) }
    var hadFocus by remember { mutableStateOf(false) }
    val view = LocalView.current
    onFocusEvent {
        // The TV's own "tick" when the cursor moves, as in every system screen (silent if the TV's sounds are off).
        // Only for a move the user made with an arrow: focus handed over by the Home itself makes no sound.
        if (it.isFocused && !hadFocus && SystemClock.uptimeMillis() - lastArrowAt < 400) {
            view.playSoundEffect(SoundEffectConstants.NAVIGATION_DOWN)
        }
        hadFocus = it.isFocused
    }.onKeyEvent { event ->
        val key = event.nativeKeyEvent
        when (key.keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> Unit
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (key.action == KeyEvent.ACTION_DOWN) lastArrowAt = SystemClock.uptimeMillis()
                return@onKeyEvent false
            }
            else -> return@onKeyEvent false
        }
        when (key.action) {
            KeyEvent.ACTION_DOWN -> {
                if (key.repeatCount == 0) { armed = true; longFired = false; onPressed?.invoke(true) }
                else if (armed && !longFired && onLongClick != null) { longFired = true; onPressed?.invoke(false); onLongClick() }
                true
            }
            KeyEvent.ACTION_UP -> {
                // The press must have started on this element: an OK released here after opening
                // something else (a dialog closing, an app returning) is not a click.
                if (armed) onPressed?.invoke(false)
                if (armed && !longFired) {
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    onClick()
                }
                armed = false; longFired = false
                true
            }
            else -> false
        }
    }
}

/** When the last arrow key went down, on any element: tells a move made by the user from one made by the Home. */
@Volatile private var lastArrowAt = 0L

/**
 * An element that changes place inside its row (apps making room while one is being moved) slides there
 * instead of jumping. Nothing runs when nothing moves.
 */
fun Modifier.slideToPlace(): Modifier = composed {
    val scope = rememberCoroutineScope()
    var target by remember { mutableStateOf(IntOffset.Zero) }
    var position by remember { mutableStateOf<Animatable<IntOffset, AnimationVector2D>?>(null) }
    onPlaced { target = it.positionInParent().round() }.offset {
        val moving = position ?: Animatable(target, IntOffset.VectorConverter).also { position = it }
        if (moving.targetValue != target) scope.launch { moving.animateTo(target, spring(dampingRatio = 0.86f, stiffness = 420f)) }
        moving.value - target
    }
}
