package de.simonwesthoff.mediawidget.media

import android.graphics.Bitmap

/**
 * Plain, Android-framework-free view of one app's media session, per
 * specs/001-media-session-widget/data-model.md (extended by specs/002-rich-media-controls/data-model.md).
 * Kept free of `MediaController`/`PlaybackState` so the selection logic that consumes it
 * ([ActiveSessionSelector]) is plain-JVM unit-testable.
 */
data class ActiveMediaSession(
    val ownerPackageName: String,
    val isPlaying: Boolean,
    val lastPositionUpdateTime: Long,
    val title: String?,
    val artist: String?,
    val coverArt: Bitmap?,
    val canSkipToPrevious: Boolean,
    val canSkipToNext: Boolean,
)
