package de.simonwesthoff.mediawidget.widget

import de.simonwesthoff.mediawidget.media.ActiveMediaSession

/** Mapping rule from specs/001-media-session-widget/data-model.md. */
object WidgetStateMapping {

    fun mapState(permissionGranted: Boolean, session: ActiveMediaSession?): WidgetDisplayState = when {
        !permissionGranted -> WidgetDisplayState.PermissionNeeded
        session == null -> WidgetDisplayState.NoMedia
        else -> WidgetDisplayState.PlaybackControl(isPlaying = session.isPlaying)
    }
}
