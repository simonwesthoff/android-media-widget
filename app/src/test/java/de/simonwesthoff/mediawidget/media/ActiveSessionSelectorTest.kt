package de.simonwesthoff.mediawidget.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActiveSessionSelectorTest {

    @Test
    fun `single playing session is selected over a paused one`() {
        val playing = ActiveMediaSession("app.a", isPlaying = true, lastPositionUpdateTime = 100)
        val paused = ActiveMediaSession("app.b", isPlaying = false, lastPositionUpdateTime = 200)

        assertEquals(playing, ActiveSessionSelector.select(listOf(playing, paused)))
    }

    @Test
    fun `most recently updated playing session wins when several are playing`() {
        val older = ActiveMediaSession("app.a", isPlaying = true, lastPositionUpdateTime = 100)
        val newer = ActiveMediaSession("app.b", isPlaying = true, lastPositionUpdateTime = 200)

        assertEquals(newer, ActiveSessionSelector.select(listOf(older, newer)))
    }

    @Test
    fun `single paused session is selected so it can be resumed`() {
        // spec.md User Story 1 Acceptance Scenario 3: a paused session must show a play control,
        // not "no media session".
        val paused = ActiveMediaSession("app.a", isPlaying = false, lastPositionUpdateTime = 100)

        assertEquals(paused, ActiveSessionSelector.select(listOf(paused)))
    }

    @Test
    fun `only paused sessions present yields the most recently updated one`() {
        val paused1 = ActiveMediaSession("app.a", isPlaying = false, lastPositionUpdateTime = 100)
        val paused2 = ActiveMediaSession("app.b", isPlaying = false, lastPositionUpdateTime = 200)

        assertEquals(paused2, ActiveSessionSelector.select(listOf(paused1, paused2)))
    }

    @Test
    fun `a playing session is preferred over a paused one`() {
        val paused = ActiveMediaSession("app.a", isPlaying = false, lastPositionUpdateTime = 500)
        val playing = ActiveMediaSession("app.b", isPlaying = true, lastPositionUpdateTime = 100)

        assertEquals(playing, ActiveSessionSelector.select(listOf(paused, playing)))
    }

    @Test
    fun `empty session list yields no active session`() {
        assertNull(ActiveSessionSelector.select(emptyList()))
    }
}
