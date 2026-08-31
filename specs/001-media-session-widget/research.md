# Phase 0 Research: Media Session Widget (MVP)

No `NEEDS CLARIFICATION` markers remained in the Technical Context after the target-device
question was resolved with the user (Android 14/15, so `minSdk` 34). This document records the
concrete implementation-approach decisions and the platform mechanics behind them.

## 1. Widget UI framework: Jetpack Glance vs. classic RemoteViews

- **Decision**: Jetpack Glance for AppWidgets (`androidx.glance:glance-appwidget`).
- **Rationale**: Glance compiles down to `RemoteViews` at runtime, so it has the exact same
  capabilities and limits as hand-written RemoteViews, but with a Compose-like Kotlin DSL, built-in
  size-aware layout (`LocalSize`), and structured action handling
  (`actionRunCallback<T : ActionCallback>`) instead of manually building `PendingIntent`s. Given
  `minSdk` 34, there is no compatibility reason to use raw RemoteViews.
- **Alternatives considered**: Hand-written `AppWidgetProvider` + `RemoteViews` — rejected as pure
  extra boilerplate for the same runtime result; nothing in this MVP needs a capability Glance
  doesn't expose.

## 2. Reading other apps' media sessions

- **Decision**: Implement a `NotificationListenerService` (`MediaSessionListenerService`). Once the
  user grants notification access (`Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`), call
  `MediaSessionManager.getActiveSessions(ComponentName)` with that service's component to obtain
  the current list of `MediaController`s, and register `MediaSessionManager.OnActiveSessionsChangedListener`
  to be notified when the set of sessions changes (app started/stopped playback session).
- **Rationale**: This is the only public Android API surface that exposes other apps' media
  sessions; it is gated entirely on notification-listener access being granted by the user in
  system settings — there is no runtime-permission dialog for it.
- **Alternatives considered**: None — there is no alternative public API for this.

## 3. Reacting to playback state changes in real time

- **Decision**: For every `MediaController` returned by `getActiveSessions`, register a
  `MediaController.Callback` and implement `onPlaybackStateChanged`/`onSessionDestroyed`. On any
  callback firing, recompute the active session via `ActiveSessionSelector` (see data-model.md) and
  push a fresh widget render via Glance's `update()`/`updateAll()`. Unregister callbacks for
  controllers that are no longer in the active-sessions list to avoid leaks.
- **Rationale**: Purely event-driven, satisfying the constitution's "no polling" requirement (V.
  Reliable, Low-Overhead Updates). The `NotificationListenerService` process is kept alive by the
  system as long as access is granted, so no separate foreground service is needed just to host
  these callback registrations.
- **Alternatives considered**: `updatePeriodMillis` periodic refresh — rejected outright; the OS
  enforces a 30-minute floor on it, far too slow, and it would still be polling rather than
  reacting to real change.

## 4. Toggling playback from the widget

- **Decision**: The widget's tap action calls the active session's
  `MediaController.getTransportControls()` and invokes `play()` or `pause()` based on the
  currently-known `PlaybackState` (`STATE_PLAYING` → call `pause()`; anything else treated as
  paused → call `play()`). Implemented as a Glance `ActionCallback` that looks up the current
  active session at execution time (not a stale reference captured earlier).
- **Rationale**: `TransportControls` is the standard, app-agnostic playback control surface tied to
  a `MediaSession`; every session that supports play/pause exposes it uniformly regardless of which
  app owns it.
- **Alternatives considered**: Sending media button `KeyEvent`s (`KEYCODE_MEDIA_PLAY_PAUSE`) via
  `dispatchMediaKeyEvent` — rejected; `TransportControls.play()/pause()` is the more direct,
  explicit API for this exact action and avoids ambiguity about which session receives a
  broadcast key event when several controllers exist.

## 5. Deep-linking to the permission settings screen

- **Decision**: Both the app's single screen and the widget's ungranted-state tap action launch
  `Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)`. Permission-granted status is checked via
  `NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)`.
- **Rationale**: This is the only system-provided deep link directly to the notification-listener
  access list; there is no scoped runtime-permission API for this capability, and no way to
  pre-select this app's specific row from the intent, but it opens the correct settings screen
  rather than a generic Settings home.
- **Alternatives considered**: None — this is the sole public mechanism.

## 6. Multiple simultaneous media sessions

- **Decision**: Implemented per spec.md's Assumptions — prefer the session currently in
  `STATE_PLAYING`; if more than one is playing, prefer the one whose `PlaybackState` was most
  recently updated (`PlaybackState.getLastPositionUpdateTime()`); if none are playing but at least
  one paused session exists, fall back to the most recently updated paused session instead (so it
  can be shown and resumed — see User Story 1 Acceptance Scenario 3); "no media session" is
  reserved for when no app has any session at all, playing or paused.
- **Rationale**: Matches the spec's documented tie-break rule and User Story 1's own acceptance
  criteria for the single-paused-session case; keeps the MVP free of a session-picker UI, which is
  explicitly out of scope. (An earlier version of this decision incorrectly filtered to
  `STATE_PLAYING` sessions only, which made a paused session indistinguishable from no session at
  all — caught via manual testing and corrected.)
- **Alternatives considered**: Surfacing a picker when multiple sessions exist — explicitly rejected
  by the spec's Assumptions as out of scope for this release.

## 7. Testing approach

- **Decision**: Unit-test `ActiveSessionSelector` (the tie-break rule) and the pure function that
  maps `(permission granted?, active session or none)` to one of the three widget display states,
  using JUnit with fake/mock `PlaybackState` data — no Android framework dependency needed for
  either. Everything else (actual widget rendering, the settings deep link, real device
  permission grant/revoke behavior) is verified manually on-device per story, per the constitution.
- **Rationale**: The only genuine *logic* in this feature is the selection/mapping rules; everything
  else is direct, thin use of platform APIs where an instrumented test would mostly be re-testing
  the Android framework itself — not justified at this scale (Simplicity & YAGNI).
- **Alternatives considered**: Robolectric or full instrumentation (`AndroidJUnit4`/Espresso)
  test suite — rejected for this MVP as disproportionate to the two small pure-logic units that
  actually need coverage; can be added later if the app grows.

## 8. Serializing widget render requests (REVERTED — did not fix the reported issue)

- **Status**: Reverted on 2026-08-31. The user retested after this change and the widget still
  didn't reliably update — so whatever the real cause of the stale-label bug is, it was not (or
  not only) the `updateAll()` coalescing race this fix targeted. `MediaSessionListenerService` is
  back to calling `MediaWidget().updateAll(applicationContext)` directly from each event callback
  (`pushUpdate()`), with no `MutableStateFlow`/serialization layer. Root cause is still open —
  see the next research entry once it's found.
- **What this WAS attempting to fix, kept for reference**: `MediaSessionListenerService` funnels every render trigger (playback-state change,
  session-list change) through a `MutableStateFlow<Long>` counter, consumed by a single
  `scope.launch { renderRequests.collect { ... updateAll() ... } }` loop, instead of calling
  `MediaWidget().updateAll()` directly from each event callback.
- **Rationale**: Found via on-device testing (real device, `adb logcat`, not simulated) —
  `MediaController.Callback.onPlaybackStateChanged` can fire multiple times in quick succession
  for a single real change (observed: 3 calls within 30ms for one toggle), and Glance's
  `updateAll()` is not guaranteed to trigger a fresh `provideGlance()` for every call made in
  quick succession or close after a prior one — one call was observed to complete with no
  exception and no re-render, leaving the widget frozen on stale content. `MutableStateFlow`
  naturally conflates values written while its collector is busy, so a single serialized
  `collect` loop coalesces bursts while still guaranteeing the *latest* request is always
  eventually rendered, independent of Glance's own internal scheduling.
- **Pitfall hit and fixed along the way**: an earlier version used `collectLatest` (to cancel a
  stale in-flight render when a newer request arrived) with a `catch (t: Throwable)` around the
  `updateAll()` call. `collectLatest` cancels the in-flight block via `CancellationException`
  when a new value arrives; catching `Throwable` broadly swallowed that cancellation instead of
  rethrowing it, which — per standard Kotlin coroutines semantics (never swallow
  `CancellationException`) — killed the *entire* collector coroutine after the first burst, so
  every render request after that point silently went nowhere. Switched to plain `collect`
  (conflation alone is sufficient here; cancel-and-restart isn't needed) and, defensively, the
  catch block now explicitly rethrows `CancellationException` before handling other throwables.
- **Alternatives considered**: Calling `updateAll()` directly per event (the original
  implementation) — this is what exhibited the bug (reported as "the widget's play/pause label
  doesn't update, always shows the same button"). A `Mutex`-guarded direct call was considered but
  rejected as more complex than a conflated flow for the same guarantee.
