# Quickstart: Validating Rich Media Controls

Extends specs/001-media-session-widget/quickstart.md — Scenarios A/B/C there (permission
onboarding, playback control, no-media state) still apply unchanged. This document adds validation
for the new content. As before: `./gradlew test` covers the pure-logic pass-through in
`WidgetStateMappingTest`; everything visual is verified manually on-device.

## Prerequisites

- Same as specs/001-media-session-widget/quickstart.md.
- At least two media apps installed: one whose current content has rich metadata (title, artist,
  embedded album art, and a multi-track queue — e.g. a music streaming app playing an album), and
  one whose content is likely to omit some metadata (e.g. a podcast/radio-stream app, or a
  single-track/live-stream source with no previous/next track).

## Scenario E — User Story 1: seeing what's playing

1. Play a track in an app with rich metadata (title, artist, album art). **Expect**: the widget
   shows that cover art as a left-side square, with title above artist on the right — confirms
   FR-001, FR-011.
2. Skip to a different track in the same app (using the app itself, not the widget yet). **Expect**:
   within about a second, the widget's cover art, title, and artist all update together to the new
   track — confirms FR-008 and research.md #4 (the `onMetadataChanged` callback actually firing,
   not just `onPlaybackStateChanged`).
3. Switch to a second app and start playing there (making it the new active session per the
   existing selection rule). **Expect**: the widget's art/title/artist switch to the second app's
   track — confirms FR-008 continues to hold across a session change, not just a track change
   within one session.

## Scenario F — User Story 2: skip controls

1. With a session mid-queue (so both directions are available), tap the next control. **Expect**:
   the source app advances a track, and the widget updates (title/artist/art per Scenario E) —
   confirms FR-006, Acceptance Scenario 1.
2. Tap the previous control. **Expect**: the source app goes back a track — confirms Acceptance
   Scenario 2.
3. Play a session where one direction is genuinely unavailable (e.g., the first track of a queue —
   no previous; or the last track — no next; or a single-track/live source — neither). **Expect**:
   the corresponding control renders visibly muted/disabled (not merely present at full color) and
   tapping it does nothing at all — confirms FR-007, Acceptance Scenario 3.
4. From the disabled state in step 3, advance playback until that direction becomes available
   (e.g., move past the first track). **Expect**: the control switches to its enabled appearance —
   confirms Acceptance Scenario 4.

## Scenario G — User Story 3: fallback text/art

1. Play content that omits title and/or artist (many podcast/live-stream apps do this for at least
   one field). **Expect**: "Unknown Title" and/or "Unknown Artist" shown exactly where the missing
   field(s) would be, while any field that *is* provided still shows its real value — confirms
   FR-003, FR-004, and Acceptance Scenario 4 (partial metadata).
2. Play content with no embedded album art. **Expect**: the default placeholder cover art shows
   instead of a blank space or broken image — confirms FR-002.

## Scenario H — Edge cases (spec.md Edge Cases)

1. **Tight layout check**: with a track showing all of art/title/artist and both skip controls
   enabled, visually confirm all three controls (previous, play/pause, next) are individually
   distinguishable and independently tappable — this is the explicit trade-off spec.md accepted for
   staying 4x1; verify it's actually usable, not just present.
2. **Neither direction available**: play a single standalone track/live stream with no queue.
   **Expect**: both skip controls render disabled simultaneously — confirms the Edge Case
   requirement that both are shown, both muted, layout unchanged.
3. **Disabled tap is truly inert**: tap a disabled control several times. **Expect**: no crash, no
   log of an attempted skip, no change in playback.

## Success criteria mapping

- SC-001 ← Scenario E steps 1-3
- SC-002 ← Scenario G steps 1-2
- SC-003 ← Scenario F steps 1-2
- SC-004 ← Scenario F step 3, Scenario H step 2 (visually apparent before tapping)
