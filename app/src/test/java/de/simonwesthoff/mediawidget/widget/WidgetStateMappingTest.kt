package de.simonwesthoff.mediawidget.widget

import de.simonwesthoff.mediawidget.media.ActiveMediaSession
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetStateMappingTest {

    private val someSession = ActiveMediaSession(
        ownerPackageName = "app.a",
        isPlaying = true,
        lastPositionUpdateTime = 1,
        title = "Some Title",
        artist = "Some Artist",
        coverArt = null,
        canSkipToPrevious = true,
        canSkipToNext = false,
    )

    @Test
    fun `permission not granted always yields PermissionNeeded`() {
        assertEquals(
            WidgetDisplayState.PermissionNeeded,
            WidgetStateMapping.mapState(permissionGranted = false, session = someSession),
        )
        assertEquals(
            WidgetDisplayState.PermissionNeeded,
            WidgetStateMapping.mapState(permissionGranted = false, session = null),
        )
    }

    @Test
    fun `granted with no active session yields NoMedia`() {
        assertEquals(
            WidgetDisplayState.NoMedia,
            WidgetStateMapping.mapState(permissionGranted = true, session = null),
        )
    }

    @Test
    fun `granted with an active session yields matching PlaybackControl`() {
        val playing = someSession.copy(isPlaying = true)
        val paused = someSession.copy(isPlaying = false)

        assertEquals(
            WidgetDisplayState.PlaybackControl(
                isPlaying = true,
                title = "Some Title",
                artist = "Some Artist",
                coverArt = null,
                canSkipToPrevious = true,
                canSkipToNext = false,
            ),
            WidgetStateMapping.mapState(permissionGranted = true, session = playing),
        )
        assertEquals(
            WidgetDisplayState.PlaybackControl(
                isPlaying = false,
                title = "Some Title",
                artist = "Some Artist",
                coverArt = null,
                canSkipToPrevious = true,
                canSkipToNext = false,
            ),
            WidgetStateMapping.mapState(permissionGranted = true, session = paused),
        )
    }

    @Test
    fun `title, artist, and skip availability pass through unchanged`() {
        val noTitleOrArtist = someSession.copy(title = null, artist = null)
        val onlySkipNext = someSession.copy(canSkipToPrevious = false, canSkipToNext = true)

        val mapped1 = WidgetStateMapping.mapState(permissionGranted = true, session = noTitleOrArtist)
            as WidgetDisplayState.PlaybackControl
        assertEquals(null, mapped1.title)
        assertEquals(null, mapped1.artist)

        val mapped2 = WidgetStateMapping.mapState(permissionGranted = true, session = onlySkipNext)
            as WidgetDisplayState.PlaybackControl
        assertEquals(false, mapped2.canSkipToPrevious)
        assertEquals(true, mapped2.canSkipToNext)
    }
}
