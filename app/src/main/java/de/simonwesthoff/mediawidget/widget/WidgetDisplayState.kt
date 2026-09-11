package de.simonwesthoff.mediawidget.widget

import android.graphics.Bitmap

/**
 * The single source of truth for what the 4x1 widget renders — exactly one of three variants at
 * any time. See specs/001-media-session-widget/data-model.md (extended by
 * specs/002-rich-media-controls/data-model.md).
 */
sealed interface WidgetDisplayState {
    data object PermissionNeeded : WidgetDisplayState
    data object NoMedia : WidgetDisplayState
    data class PlaybackControl(
        val isPlaying: Boolean,
        val title: String?,
        val artist: String?,
        val coverArt: Bitmap?,
        val canSkipToPrevious: Boolean,
        val canSkipToNext: Boolean,
    ) : WidgetDisplayState
}
