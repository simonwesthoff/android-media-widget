package de.simonwesthoff.mediawidget.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import de.simonwesthoff.mediawidget.media.MediaSessionListenerService

/** See contracts/widget-actions.md §Skip to previous. Only wired up when canSkipToPrevious is true (MediaWidget.kt). */
class SkipToPreviousAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val controller = MediaSessionListenerService.resolveActiveController() ?: return
        controller.transportControls.skipToPrevious()
    }
}
