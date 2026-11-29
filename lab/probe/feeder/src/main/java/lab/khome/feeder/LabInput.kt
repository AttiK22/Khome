package lab.khome.feeder

import android.content.Context
import android.media.tv.TvInputService
import android.net.Uri
import android.view.Surface

/** Lab only: a TV input the system lists like a tuner, so KHome's input tiles can be tried on an emulator. */
class LabInput : TvInputService() {
    override fun onCreateSession(inputId: String): Session = object : Session(this) {
        override fun onRelease() {}
        override fun onSetSurface(surface: Surface?) = true
        override fun onSetStreamVolume(volume: Float) {}
        override fun onTune(channelUri: Uri?) = true
        override fun onSetCaptionEnabled(enabled: Boolean) {}
    }
}
