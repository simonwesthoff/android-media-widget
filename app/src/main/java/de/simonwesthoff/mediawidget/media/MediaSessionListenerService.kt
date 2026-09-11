package de.simonwesthoff.mediawidget.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.ThumbnailUtils
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.util.Log
import androidx.glance.appwidget.updateAll
import de.simonwesthoff.mediawidget.permission.NotificationAccess
import de.simonwesthoff.mediawidget.widget.MediaWidget
import de.simonwesthoff.mediawidget.widget.WidgetDisplayState
import de.simonwesthoff.mediawidget.widget.WidgetStateMapping
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * The only way to observe other apps' media sessions (see
 * specs/001-media-session-widget/contracts/system-integration.md, extended by
 * specs/002-rich-media-controls/contracts/system-integration.md). Stays alive for as long as
 * the user keeps notification-listener access granted, and pushes a widget update on every
 * relevant system event — no polling.
 */
class MediaSessionListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val componentName by lazy { ComponentName(this, MediaSessionListenerService::class.java) }
    private var currentControllers: List<MediaController> = emptyList()

    private val playbackCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = pushUpdate()

        // Required separately from onPlaybackStateChanged: a track can change within an unbroken
        // play state (e.g. gapless queue playback), which fires only this callback. Missing this
        // override would leave cover art/title/artist stale after such a change even though
        // play/pause/skip stay correct. See research.md #4.
        override fun onMetadataChanged(metadata: MediaMetadata?) = pushUpdate()

        override fun onSessionDestroyed() = pushUpdate()
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            Log.d("MediaSessionListenerService", "Session changed: ${controllers?.map { it.packageName }}")
            refreshControllers(controllers.orEmpty())
        }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        val manager = getSystemService(MediaSessionManager::class.java)
        manager.addOnActiveSessionsChangedListener(sessionsChangedListener, componentName)
        refreshControllers(manager.getActiveSessions(componentName))
    }

    override fun onListenerDisconnected() {
        val manager = getSystemService(MediaSessionManager::class.java)
        manager.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        refreshControllers(emptyList())
        instance = null
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    /** Registers/unregisters [playbackCallback] only for controllers that actually entered/left the set. */
    private fun refreshControllers(controllers: List<MediaController>) {
        val previousByToken = currentControllers.associateBy { it.sessionToken }
        val nextByToken = controllers.associateBy { it.sessionToken }

        (previousByToken.keys - nextByToken.keys).forEach { token ->
            previousByToken.getValue(token).unregisterCallback(playbackCallback)
        }
        (nextByToken.keys - previousByToken.keys).forEach { token ->
            nextByToken.getValue(token).registerCallback(playbackCallback)
        }

        currentControllers = controllers
        pushUpdate()
    }

    private fun pushUpdate() {
        scope.launch {
            MediaWidget().updateAll(applicationContext)
        }
    }

    companion object {
        @Volatile
        private var instance: MediaSessionListenerService? = null

        /** Used by [de.simonwesthoff.mediawidget.widget.MediaWidget] to render the current state. */
        fun currentDisplayState(context: Context): WidgetDisplayState {
            val sessions = instance?.currentControllers.orEmpty().mapNotNull { it.toActiveMediaSessionOrNull() }
            val active = ActiveSessionSelector.select(sessions)
            return WidgetStateMapping.mapState(NotificationAccess.isGranted(context), active)
        }

        /**
         * Re-resolves the active session's real [MediaController] at call time — used by the
         * widget's toggle/skip actions, per contracts/widget-actions.md (not a stale render-time
         * value).
         */
        fun resolveActiveController(): MediaController? {
            val service = instance ?: return null
            val sessions = service.currentControllers.mapNotNull { it.toActiveMediaSessionOrNull() }
            val active = ActiveSessionSelector.select(sessions) ?: return null
            return service.currentControllers.firstOrNull { it.packageName == active.ownerPackageName }
        }
    }
}

private fun MediaController.toActiveMediaSessionOrNull(): ActiveMediaSession? {
    val state = playbackState ?: return null
    val trackMetadata = metadata
    return ActiveMediaSession(
        ownerPackageName = packageName,
        isPlaying = state.state == PlaybackState.STATE_PLAYING,
        lastPositionUpdateTime = state.lastPositionUpdateTime,
        title = trackMetadata?.resolvedTitle(),
        artist = trackMetadata?.resolvedArtist(),
        coverArt = trackMetadata?.resolvedCoverArt(),
        canSkipToPrevious = (state.actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L,
        canSkipToNext = (state.actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L,
    )
}

/** DISPLAY_TITLE -> TITLE fallback chain; blank-or-absent both normalize to null. See research.md #2. */
private fun MediaMetadata.resolvedTitle(): String? =
    getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.takeUnless { it.isBlank() }
        ?: getString(MediaMetadata.METADATA_KEY_TITLE)?.takeUnless { it.isBlank() }

/** ARTIST -> ALBUM_ARTIST fallback chain; blank-or-absent both normalize to null. See research.md #2. */
private fun MediaMetadata.resolvedArtist(): String? =
    getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeUnless { it.isBlank() }
        ?: getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeUnless { it.isBlank() }

/** Downscaled square size for embedded cover art, well under RemoteViews' transaction size limits. See research.md #5. */
private const val COVER_ART_SIZE_PX = 128

/**
 * ALBUM_ART -> ART fallback chain (embedded bitmaps only — never a URI field, see research.md #1),
 * downscaled to a small fixed size before it ever reaches [ActiveMediaSession]. A decode/downscale
 * failure on a corrupt or degenerate source bitmap is treated as "no cover art" rather than
 * propagated as a crash (spec.md Edge Cases; research.md #5).
 */
private fun MediaMetadata.resolvedCoverArt(): Bitmap? {
    val source = getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: getBitmap(MediaMetadata.METADATA_KEY_ART)
        ?: return null
    return try {
        ThumbnailUtils.extractThumbnail(source, COVER_ART_SIZE_PX, COVER_ART_SIZE_PX)
    } catch (t: Throwable) {
        null
    }
}
