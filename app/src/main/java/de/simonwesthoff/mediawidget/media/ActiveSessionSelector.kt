package de.simonwesthoff.mediawidget.media
import android.util.Log

/**
 * Selection Rule from specs/001-media-session-widget/data-model.md: prefer a session that is
 * actually playing (tie-break by most recently updated); if none are playing but at least one
 * paused session exists, control the most recently updated paused one instead (so it can be
 * resumed - see spec.md User Story 1 Acceptance Scenario 3); only when there is no session at
 * all is there no active session.
 */
object ActiveSessionSelector {

    fun select(sessions: List<ActiveMediaSession>): ActiveMediaSession? {
        val playing = sessions.filter { it.isPlaying }
        if (playing.isNotEmpty()) return playing.maxByOrNull { it.lastPositionUpdateTime }
        return sessions.maxByOrNull { it.lastPositionUpdateTime }
            .also {
                Log.d("ActiveSessionSelector", "chose ${it?.ownerPackageName} as active media session")
            }
    }
}
