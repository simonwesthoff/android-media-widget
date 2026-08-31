# Contract: Widget Tap Actions

The 4x1 widget exposes exactly two distinct tap actions, one per interactive `WidgetDisplayState`
(see `../data-model.md`). `NoMedia` has no tap action — tapping it does nothing, per spec.md
Assumptions.

## Action: Open notification-listener settings

- **Trigger**: Any tap on the widget while its state is `PermissionNeeded`.
- **Effect**: Launches `Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)`. No parameters are
  passed to pre-select this app's row (the platform intent does not support that); it opens the
  listener-access list, from which the user must find and enable this app themselves.
- **Preconditions**: None — always available in this state.
- **Postconditions**: No state change is guaranteed synchronously. The widget continues showing
  `PermissionNeeded` until the next update cycle observes `PermissionState.isGranted == true`
  (triggered by the app resuming, or the next time the widget is redrawn/interacted with — see
  FR-009). This action never crashes or errors, even if the user backs out without granting
  access (spec.md Edge Cases).
- **Maps to**: spec.md FR-008, User Story 2 Acceptance Scenario 4.

## Action: Toggle playback

- **Trigger**: Any tap on the widget while its state is `PlaybackControl(isPlaying)`.
- **Effect**: Re-resolves the current `ActiveMediaSession` at execution time (not a value captured
  when the widget was last rendered — the session set may have changed between render and tap),
  then calls `TransportControls.pause()` if `isPlaying == true`, or `TransportControls.play()` if
  `isPlaying == false`.
- **Preconditions**: An `ActiveMediaSession` exists at execution time. If it no longer does (e.g.
  playback stopped in the instant between render and tap), the action is a no-op and the next
  widget update will naturally transition to `NoMedia`.
- **Postconditions**: The owning app's playback state changes accordingly; the next
  `MediaController.Callback.onPlaybackStateChanged` event triggers a widget re-render reflecting
  the new `isPlaying` value.
- **Maps to**: spec.md FR-005, User Story 1 Acceptance Scenarios 2 & 3.

## Non-contract: no other surfaces

No long-press, swipe, or configuration-activity interaction is defined for this MVP — the widget
has no configuration options (spec.md FR-010 / Assumptions).
