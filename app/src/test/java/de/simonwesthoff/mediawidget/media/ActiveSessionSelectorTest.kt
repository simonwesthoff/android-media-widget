package de.simonwesthoff.mediawidget.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActiveSessionSelectorTest {

    // Selection is based solely on isPlaying/lastPositionUpdateTime (data-model.md), so the
    // title/artist/coverArt/canSkip* fields added by specs/002-rich-media-controls are
    // irrelevant to this test's assertions — fixed placeholder values keep call sites short.
    private fun session(pkg: String, isPlaying: Boolean, updated: Long) = ActiveMediaSession(
        ownerPackageName = pkg,
        isPlaying = isPlaying,
        lastPositionUpdateTime = updated,
        title = null,
        artist = null,
        coverArt = null,
        canSkipToPrevious = false,
        canSkipToNext = false,
    )

    @Test
    fun `single playing session is selected over a paused one`() {
        val playing = session("app.a", isPlaying = true, updated = 100)
        val paused = session("app.b", isPlaying = false, updated = 200)

        assertEquals(playing, ActiveSessionSelector.select(listOf(playing, paused)))
    }

    @Test
    fun `most recently updated playing session wins when several are playing`() {
        val older = session("app.a", isPlaying = true, updated = 100)
        val newer = session("app.b", isPlaying = true, updated = 200)

        assertEquals(newer, ActiveSessionSelector.select(listOf(older, newer)))
    }

    @Test
    fun `single paused session is selected so it can be resumed`() {
        // spec.md User Story 1 Acceptance Scenario 3: a paused session must show a play control,
        // not "no media session".
        val paused = session("app.a", isPlaying = false, updated = 100)

        assertEquals(paused, ActiveSessionSelector.select(listOf(paused)))
    }

    @Test
    fun `only paused sessions present yields the most recently updated one`() {
        val paused1 = session("app.a", isPlaying = false, updated = 100)
        val paused2 = session("app.b", isPlaying = false, updated = 200)

        assertEquals(paused2, ActiveSessionSelector.select(listOf(paused1, paused2)))
    }

    @Test
    fun `a playing session is preferred over a paused one`() {
        val paused = session("app.a", isPlaying = false, updated = 500)
        val playing = session("app.b", isPlaying = true, updated = 100)

        assertEquals(playing, ActiveSessionSelector.select(listOf(paused, playing)))
    }

    @Test
    fun `empty session list yields no active session`() {
        assertNull(ActiveSessionSelector.select(emptyList()))
    }
}
