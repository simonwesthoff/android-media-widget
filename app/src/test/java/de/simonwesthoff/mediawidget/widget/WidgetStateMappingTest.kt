package de.simonwesthoff.mediawidget.widget

import de.simonwesthoff.mediawidget.media.ActiveMediaSession
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetStateMappingTest {

    private val someSession = ActiveMediaSession("app.a", isPlaying = true, lastPositionUpdateTime = 1)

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
            WidgetDisplayState.PlaybackControl(isPlaying = true),
            WidgetStateMapping.mapState(permissionGranted = true, session = playing),
        )
        assertEquals(
            WidgetDisplayState.PlaybackControl(isPlaying = false),
            WidgetStateMapping.mapState(permissionGranted = true, session = paused),
        )
    }
}
