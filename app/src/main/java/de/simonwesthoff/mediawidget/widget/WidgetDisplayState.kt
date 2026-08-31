package de.simonwesthoff.mediawidget.widget

/**
 * The single source of truth for what the 4x1 widget renders — exactly one of three variants at
 * any time. See specs/001-media-session-widget/data-model.md.
 */
sealed interface WidgetDisplayState {
    data object PermissionNeeded : WidgetDisplayState
    data object NoMedia : WidgetDisplayState
    data class PlaybackControl(val isPlaying: Boolean) : WidgetDisplayState
}
