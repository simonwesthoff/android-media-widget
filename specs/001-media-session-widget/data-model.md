# Phase 1 Data Model: Media Session Widget (MVP)

There is no persisted data in this feature (see `research.md` §Storage) — every entity below is
derived live from system state on each recomposition/update, never written to disk. This document
describes their shape and the transformation rules between them, not a database schema.

## PermissionState

Whether the app currently has notification-listener access.

| Field | Type | Notes |
|---|---|---|
| `isGranted` | Boolean | `true` iff this app's package is in `NotificationManagerCompat.getEnabledListenerPackages()`. Re-checked on every widget update and on `MainActivity` resume — never cached across checks. |

## ActiveMediaSession

The single session, if any, the widget currently displays and controls. Derived by
`ActiveSessionSelector` from the full list of `MediaController`s returned by
`MediaSessionManager.getActiveSessions()` — see Selection Rule below.

| Field | Type | Notes |
|---|---|---|
| `ownerPackageName` | String | The app that owns the session; not shown in the UI for this MVP, but used to identify which `MediaController` is "the" active one across callback events. |
| `isPlaying` | Boolean | `true` iff `PlaybackState.state == STATE_PLAYING`. Anything else (paused, stopped, buffering, none) is treated as "not playing" for display/toggle purposes. |
| `lastPositionUpdateTime` | Long (epoch ms) | From `PlaybackState.getLastPositionUpdateTime()`. Used only as the tie-break when multiple sessions are simultaneously `STATE_PLAYING`. |

**Selection Rule** (`ActiveSessionSelector`, pure function, unit-tested):

1. Take all controllers from `getActiveSessions()` whose `PlaybackState != null`.
2. Filter to those with `state == STATE_PLAYING`. If one or more remain, the `ActiveMediaSession`
   is the one with the greatest `lastPositionUpdateTime` (the single one, if only one is playing).
3. Otherwise (nothing is playing), fall back to all sessions from step 1 regardless of state — if
   any exist, the `ActiveMediaSession` is the one with the greatest `lastPositionUpdateTime` (so a
   paused session can still be shown and resumed, per spec.md User Story 1 Acceptance Scenario 3).
4. Only if no sessions exist at all (no app has any session, playing or paused) is there no
   `ActiveMediaSession` — this is the "no media session" case, per spec.md Assumptions.

## WidgetDisplayState

The single source of truth for what the 4x1 widget renders. Exactly one of three variants at any
time — this is the enum the widget's Glance composable switches on, and the type
`WidgetStateMapping` (unit-tested) produces from `PermissionState` + `ActiveMediaSession?`.

| Variant | When | Renders |
|---|---|---|
| `PermissionNeeded` | `PermissionState.isGranted == false` | Text "grant permissions to see media"; tap → opens `ACTION_NOTIFICATION_LISTENER_SETTINGS` |
| `NoMedia` | Permission granted, `ActiveMediaSession == null` | Text "no media session"; no tap action (per spec.md Assumptions) |
| `PlaybackControl(isPlaying: Boolean)` | Permission granted, `ActiveMediaSession != null` | Play or pause icon matching `isPlaying`; tap → toggles playback on the active session via `TransportControls` |

**Mapping rule** (pure function):

```text
mapState(permission, session) =
  if !permission.isGranted        -> PermissionNeeded
  else if session == null         -> NoMedia
  else                             -> PlaybackControl(isPlaying = session.isPlaying)
```

## Relationships

```text
PermissionState ─┐
                  ├─▶ WidgetStateMapping ─▶ WidgetDisplayState ─▶ (rendered by MediaWidget)
ActiveMediaSession* ┘        ▲
       ▲                     │
       │              ActiveSessionSelector
       │                     │
  MediaController[] ◀── MediaSessionManager.getActiveSessions()
       ▲
MediaSessionListenerService (NotificationListenerService; owns the callbacks that trigger recomputation)
```

No entity has a lifecycle beyond "recomputed on the next relevant system event" — there are no
create/update/delete operations to define, and no state transitions other than the mapping above.
