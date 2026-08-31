package de.simonwesthoff.mediawidget.media

import android.content.ComponentName
import android.content.Context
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
 * specs/001-media-session-widget/contracts/system-integration.md). Stays alive for as long as
 * the user keeps notification-listener access granted, and pushes a widget update on every
 * relevant system event — no polling.
 */
class MediaSessionListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val componentName by lazy { ComponentName(this, MediaSessionListenerService::class.java) }
    private var currentControllers: List<MediaController> = emptyList()

    private val playbackCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = pushUpdate()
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
         * widget's toggle action, per contracts/widget-actions.md (not a stale render-time value).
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
    return ActiveMediaSession(
        ownerPackageName = packageName,
        isPlaying = state.state == PlaybackState.STATE_PLAYING,
        lastPositionUpdateTime = state.lastPositionUpdateTime,
    )
}
