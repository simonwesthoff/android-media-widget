package de.simonwesthoff.mediawidget.permission

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/**
 * Checks and requests the one permission this app needs: notification-listener access, which
 * is what unlocks [android.media.session.MediaSessionManager.getActiveSessions] for other apps'
 * sessions. See specs/001-media-session-widget/contracts/system-integration.md.
 */
object NotificationAccess {

    fun isGranted(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    /** Opens the system's notification-access list directly; there is no scoped runtime-permission API for this. */
    fun settingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
