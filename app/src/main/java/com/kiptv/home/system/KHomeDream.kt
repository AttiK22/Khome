package com.kiptv.home.system

import android.os.Bundle
import android.service.dreams.DreamService
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.kiptv.home.KHomeApp
import com.kiptv.home.ui.Screensaver

/**
 * KHome's screensaver, offered to the TV like any other: it appears in the TV's own list of screensavers and is
 * shown only if the user picks it there. KHome never changes which screensaver the TV uses.
 */
class KHomeDream : DreamService(), LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        saved.performRestore(null)
        registry.currentState = Lifecycle.State.CREATED
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // Any key wakes the TV up (the system's own rule for a screensaver that is not interactive).
        isInteractive = false
        isFullscreen = true
        setContentView(ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@KHomeDream)
            setViewTreeSavedStateRegistryOwner(this@KHomeDream)
            setContent { Screensaver() }
        })
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        registry.currentState = Lifecycle.State.RESUMED
        // The pictures come from what the apps publish: read it now (the Home is not on screen to do it).
        (application as KHomeApp).shelf.onShown()
    }

    override fun onDreamingStopped() {
        (application as KHomeApp).shelf.onHidden()
        registry.currentState = Lifecycle.State.CREATED
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        registry.currentState = Lifecycle.State.DESTROYED
        super.onDetachedFromWindow()
    }
}

/** The screensaver on demand, from KHome's settings ("See it"): any key ends it. */
class ScreensaverPreview : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Screensaver() }
    }

    override fun onStart() {
        super.onStart()
        (application as KHomeApp).shelf.onShown()
    }

    override fun onStop() {
        (application as KHomeApp).shelf.onHidden()
        super.onStop()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_UP) finish()
        return true
    }
}
