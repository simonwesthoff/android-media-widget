package de.simonwesthoff.mediawidget.widget

import de.simonwesthoff.mediawidget.media.ActiveMediaSession

/**
 * Mapping rule from specs/001-media-session-widget/data-model.md. The new fields added by
 * specs/002-rich-media-controls (title/artist/coverArt/canSkipToPrevious/canSkipToNext) are
 * copied straight through with no transformation — fallback-text/image resolution happens at
 * render time, not here (data-model.md).
 */
object WidgetStateMapping {

    fun mapState(permissionGranted: Boolean, session: ActiveMediaSession?): WidgetDisplayState = when {
        !permissionGranted -> WidgetDisplayState.PermissionNeeded
        session == null -> WidgetDisplayState.NoMedia
        else -> WidgetDisplayState.PlaybackControl(
            isPlaying = session.isPlaying,
            title = session.title,
            artist = session.artist,
            coverArt = session.coverArt,
            canSkipToPrevious = session.canSkipToPrevious,
            canSkipToNext = session.canSkipToNext,
        )
    }
}
