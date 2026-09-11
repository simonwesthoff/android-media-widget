# Contract: New Widget Tap Actions

Extends specs/001-media-session-widget/contracts/widget-actions.md — the existing "Open
notification-listener settings" and "Toggle playback" actions are unchanged. This document covers
only the two new ones. Cover art, title, and artist remain non-interactive (spec.md Assumptions:
"no new tap targets beyond play/pause and skip").

## Action: Skip to previous

- **Trigger**: A tap on the skip-to-previous control, only when `canSkipToPrevious` is `true` for
  the currently rendered `PlaybackControl` state — when `false`, no `clickable` modifier is
  attached to this control at all (research.md #7), so this trigger cannot fire.
- **Effect**: Re-resolves the current active session's real `MediaController` at execution time
  (same pattern as the existing `TogglePlaybackAction` — not a stale render-time reference), then
  calls `TransportControls.skipToPrevious()`.
- **Preconditions**: An `ActiveMediaSession` exists at execution time with `canSkipToPrevious ==
  true` at render time. If the active session has changed or vanished between render and tap
  (same race window documented in the existing "Toggle playback" contract), the action is a no-op.
- **Postconditions**: Best-effort — the owning app may or may not actually change tracks; no
  synchronous confirmation. The next `onMetadataChanged`/`onPlaybackStateChanged` callback (per
  research.md #4) drives the widget to reflect whatever actually happened.
- **Maps to**: spec.md FR-006, FR-007; User Story 2 Acceptance Scenarios 2 & 3.

## Action: Skip to next

- **Trigger**: A tap on the skip-to-next control, only when `canSkipToNext` is `true`.
- **Effect**: Same pattern as Skip to previous, calling `TransportControls.skipToNext()`.
- **Preconditions/Postconditions**: Same as Skip to previous.
- **Maps to**: spec.md FR-006, FR-007; User Story 2 Acceptance Scenarios 1 & 3.

## Non-contract: disabled state is not a separate action

There is no "attempt to skip when unavailable" action to define — per research.md #7, a disabled
control simply has no action wired to it at all. Tapping it is indistinguishable, at the input
level, from tapping empty widget background.
