# Contract: Android System API Integration

This app has no external API of its own; its only "contracts" are with the Android platform. This
document pins the exact system surfaces this feature depends on, so an implementer isn't left
guessing which call/intent/constant to use.

## Permission check

- **Call**: `NotificationManagerCompat.getEnabledListenerPackages(context)` → `Set<String>`
- **Contract**: Granted iff the set contains `context.packageName`.
- **Cost/behavior**: Synchronous, local, cheap — safe to call on every widget update and on
  `MainActivity.onResume()`.

## Permission grant deep link

- **Call**: `startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))`
- **Contract**: Opens the system's notification-access list screen directly (not a general Settings
  screen). No result is returned to the caller — the app/widget must re-check
  `getEnabledListenerPackages()` on its own next update rather than expecting an `onActivityResult`
  callback.

## Notification listener service

- **Declaration**: A service extending `NotificationListenerService`, declared in
  `AndroidManifest.xml` with:
  - `android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"`
  - An intent filter for `android.service.notification.NotificationListenerService`
- **Contract**: The system binds this service once the user grants access in settings, and keeps it
  running (restarting it as needed) for as long as access remains granted. This service is where
  `MediaSessionManager.getActiveSessions()` calls and `MediaController.Callback` registrations live
  — it must not be a passive stub.

## Active session enumeration + change notification

- **Call**: `mediaSessionManager.getActiveSessions(ComponentName)` → `List<MediaController>`, where
  the `ComponentName` identifies this app's `NotificationListenerService`.
- **Call**: `mediaSessionManager.addOnActiveSessionsChangedListener(listener, ComponentName)` to be
  notified when the list itself changes (a session starts or ends), separate from a given session's
  playback state changing.
- **Contract**: Throws `SecurityException` if notification-listener access is not currently granted
  — callers must gate this behind the permission check above, and must handle the access being
  revoked while already running (spec.md Edge Cases: widget must fall back to `PermissionNeeded`).

## Per-session state changes

- **Call**: `mediaController.registerCallback(MediaController.Callback)`, overriding at minimum
  `onPlaybackStateChanged(PlaybackState?)` and `onSessionDestroyed()`.
- **Contract**: Fires asynchronously on the calling thread's looper whenever the owning app changes
  play/pause/stop state or tears down the session. Callbacks must be unregistered
  (`unregisterCallback`) for controllers that drop out of `getActiveSessions()` to avoid leaking
  references to dead sessions.

## Playback control

- **Call**: `mediaController.transportControls.play()` / `.pause()`
- **Contract**: Best-effort — the owning app may ignore the command (e.g., it doesn't support
  `ACTION_PLAY` in its current state). No synchronous confirmation; success is observed indirectly
  via the next `onPlaybackStateChanged` callback.

## Widget push update

- **Call**: Glance's `GlanceAppWidget.update(context, glanceId)` / `updateAll(context)`, invoked from
  within `MediaSessionListenerService`'s callback handlers.
- **Contract**: No rate limit is enforced by the OS on explicitly-triggered updates from the owning
  app's own process (unlike the 30-minute floor on `updatePeriodMillis` periodic refresh, which this
  feature does not use — see `../research.md` §3).
