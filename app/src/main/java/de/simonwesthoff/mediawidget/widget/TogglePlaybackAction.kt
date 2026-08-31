package de.simonwesthoff.mediawidget.widget

import android.content.Context
import android.media.session.PlaybackState
import android.util.Log
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import de.simonwesthoff.mediawidget.media.MediaSessionListenerService

/** See contracts/widget-actions.md §Toggle playback. */
class TogglePlaybackAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val controller = MediaSessionListenerService.resolveActiveController() ?: return
        if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
            controller.transportControls.pause()
            Log.d("TogglePlaybackAction", "Paused")
        }
        else {
            controller.transportControls.play()
            Log.d("TogglePlaybackAction", "Played")
        }
    }
}
