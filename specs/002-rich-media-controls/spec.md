# Feature Specification: Rich Media Controls

**Feature Branch**: `002-rich-media-controls`

**Created**: 2026-09-01

**Status**: Draft

**Input**: User description: "Extend the widget to also include the cover art, title and artist of the media session and also provide a prev and next button. If there's no cover art, use a default cover art, if there is no title it should say "Unknown Title". If there is no artist, it shall say "Unknown Artist". If a button like prev or next is unavailable, it should be disabled."

This feature extends the existing home-screen widget (specs/001-media-session-widget) — it does not
replace it. Everything already delivered there (permission onboarding, the play/pause control, the
"no media session" / "grant permissions" states, the active-session selection rule) continues to
apply unchanged; this spec covers only what's new: track information display and skip controls.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - See what's currently playing at a glance (Priority: P1)

As the device owner, when something is playing, I want to see its cover art, title, and artist
directly on the home-screen widget, so I know what's playing without unlocking my phone or opening
any app.

**Why this priority**: This is the primary new value of this feature — everything else (skip
controls, fallback text) exists to support or polish this at-a-glance information display.

**Independent Test**: With permission already granted, play a track in any app that reports cover
art, title, and artist. Verify all three appear correctly on the widget. Switch to a different
track or a different app's session and verify the display updates to match.

**Acceptance Scenarios**:

1. **Given** a media session is active and reports cover art, title, and artist, **When** the
   widget is displayed, **Then** it shows that cover art, title, and artist.
2. **Given** the active session changes (a new track starts, or a different app becomes the active
   session per the existing selection rule), **When** the widget next updates, **Then** the
   displayed cover art, title, and artist change to match the new active session.
3. **Given** the widget is in the "no media session" or "grant permissions to see media" state
   (per the existing feature), **When** it is displayed, **Then** no cover art, title, or artist
   are shown — those states are unchanged by this feature.

---

### User Story 2 - Skip to the next or previous track (Priority: P2)

As the device owner, I want previous and next buttons on the widget alongside the existing
play/pause control, so I can change tracks without opening the app — and I want a button to
plainly look unusable when skipping isn't currently possible, rather than doing nothing when I tap
it.

**Why this priority**: A real, valuable control addition, but the app is already useful without it
(User Story 1 and the existing play/pause control stand on their own); this is additive.

**Independent Test**: With a session actively playing a queue that supports both directions, tap
next and verify the source app advances to the next track and the widget updates; tap previous and
verify it goes back. Separately, with a session where one direction is unavailable (e.g., first
track in a queue with no previous), verify that button is visibly disabled and tapping it does
nothing.

**Acceptance Scenarios**:

1. **Given** the active session currently allows skipping to the next track, **When** the user taps
   the next control, **Then** the session advances to the next track and the widget reflects the
   new track's information per User Story 1.
2. **Given** the active session currently allows skipping to the previous track, **When** the user
   taps the previous control, **Then** the session moves to the previous track accordingly.
3. **Given** the active session currently does *not* allow skipping to the next (or previous)
   track, **When** the widget is displayed, **Then** that control is shown in a visibly disabled
   state, and tapping it has no effect.
4. **Given** a control was disabled because skipping was unavailable, **When** the session's
   available actions change (e.g., a track starts playing partway through a queue, making
   "previous" newly available), **Then** the widget updates to show that control as enabled.

---

### User Story 3 - Sensible fallbacks when track information is incomplete (Priority: P3)

As a user, when the currently active session doesn't report a title, artist, or cover art, I want
the widget to show a clear placeholder for the missing piece rather than a blank space or a
broken-looking layout.

**Why this priority**: A correctness/polish concern that prevents the widget from looking broken;
User Stories 1 and 2 already deliver the core value even before this is refined.

**Independent Test**: Play a session that omits one or more of cover art, title, or artist (many
apps omit these for certain content, e.g., live radio streams) and verify the correct fallback
text/image appears for each missing piece, while whatever *is* provided still displays correctly.

**Acceptance Scenarios**:

1. **Given** the active session does not report a title, **When** the widget is displayed, **Then**
   it shows the text "Unknown Title" in place of the title.
2. **Given** the active session does not report an artist, **When** the widget is displayed,
   **Then** it shows the text "Unknown Artist" in place of the artist.
3. **Given** the active session does not report cover art, **When** the widget is displayed,
   **Then** it shows a default placeholder cover art image in place of the cover art.
4. **Given** a session reports some but not all of these fields (e.g., title but no artist),
   **When** the widget is displayed, **Then** the provided fields show their real values and only
   the missing fields show their fallback.

---

### Edge Cases

- What happens when cover art is reported but fails to load (corrupt data, unsupported format)?
  The widget MUST fall back to the default placeholder cover art rather than showing a broken image
  or blank space.
- What happens when neither skip-to-previous nor skip-to-next is available (e.g., a single
  standalone track, or a live stream)? Both controls MUST be shown, both disabled — not hidden —
  so the layout stays consistent regardless of what's playing.
- What happens when the user taps a disabled skip control? Nothing happens; no error, no crash,
  no attempted skip.
- What happens when the active session changes to a different app mid-display (per the existing
  multi-session selection rule from specs/001-media-session-widget)? Cover art, title, artist, and
  the enabled/disabled state of both skip controls MUST all update together to reflect the newly
  active session — never a mix of old and new session data.
- What happens when a title or artist is reported as an empty string rather than absent entirely?
  Treated the same as not being reported — the fallback text is shown.
- Fitting cover art, two lines of text, and three controls into a single 4x1 row (per FR-010/FR-011)
  is inherently tight. Despite this, each of the three controls (previous, play/pause, next) MUST
  remain individually distinguishable and tappable as its own control — none may become so small
  that adjacent controls are hard to tell apart or reliably hit.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: When a media session is active (the existing play/pause "PlaybackControl" state),
  the widget MUST display that session's cover art, title, and artist.
- **FR-002**: The widget MUST display a default placeholder cover art image whenever the active
  session does not provide cover art, or its cover art cannot be loaded.
- **FR-003**: The widget MUST display the text "Unknown Title" whenever the active session does
  not provide a title (including an empty title).
- **FR-004**: The widget MUST display the text "Unknown Artist" whenever the active session does
  not provide an artist (including an empty artist).
- **FR-005**: The widget MUST provide a skip-to-previous control and a skip-to-next control, shown
  together with the existing play/pause control whenever a media session is active.
- **FR-006**: Tapping the skip-to-next control MUST instruct the active session to advance to the
  next track; tapping the skip-to-previous control MUST instruct it to move to the previous track.
- **FR-007**: Each skip control MUST independently reflect whether that specific action (previous
  or next) is currently available on the active session — MUST be shown enabled when available and
  disabled (visibly, and non-functional) when not, rather than being hidden.
- **FR-008**: Cover art, title, artist, and both skip controls' enabled/disabled state MUST all be
  derived from the same active session identified by the existing active-session selection rule —
  no separate or inconsistent session selection for this new content.
- **FR-009**: The existing "no media session" and "grant permissions to see media" states (from
  specs/001-media-session-widget) remain unchanged: none of the new content (cover art, title,
  artist, skip controls) is shown in those states.
- **FR-010**: The widget MUST remain a 4-column-by-1-row grid size — the same footprint as
  specs/001-media-session-widget — despite the additional content; no larger widget size is
  introduced by this feature.
- **FR-011**: The widget's layout, when a media session is active, MUST be: cover art shown as a
  square on the left side; the remaining area on the right split into two vertically-stacked
  sections — the upper section showing the title and the artist, and the lower section showing the
  skip-to-previous, play/pause, and skip-to-next controls, in that left-to-right order.

Note: FR-010 and FR-011 make an explicit, deliberate trade-off — the requester has accepted that
fitting cover art, two lines of text, and three controls into a single-row 4x1 widget will be
visually cramped, in exchange for keeping one consistent widget footprint across both features.
See Edge Cases for the resulting constraint this places on control tappability.

### Key Entities

- **Track Metadata**: The cover art, title, and artist associated with the currently active media
  session. Title and artist are text with defined fallback text when absent; cover art is an image
  with a defined default placeholder when absent or unloadable.
- **Skip Availability**: Whether skip-to-previous and skip-to-next are each currently possible for
  the active session — two independent yes/no values that can change while the same session
  remains active (e.g., partway through a queue vs. at its start or end).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A user can correctly identify the title and artist of whatever is currently playing,
  for any app that reports this information, without opening any app.
- **SC-002**: Whenever a session omits title, artist, or cover art, the widget shows a clear
  placeholder for exactly the missing piece(s) 100% of the time — never a blank space or a layout
  that looks broken.
- **SC-003**: A user can skip to the next or previous track directly from the home screen in a
  single tap, whenever the active session currently supports that direction.
- **SC-004**: Whenever skipping in a given direction is not currently possible, a user can tell
  that just by looking at the widget — without needing to tap it and observe nothing happen.

## Assumptions

- **One widget, not two**: This feature extends the single existing widget with richer content; it
  does not introduce a second, separate "basic" widget option. Grid size and layout are now
  explicitly specified (FR-010, FR-011) rather than deferred — the widget stays 4x1.
- **No new tap targets beyond play/pause and skip**: Cover art, title, and artist text are
  informational only in this release — tapping them does not launch the source app or do anything
  else; consistent with the project's Widget-Only Scope principle. Only the play/pause control
  (existing) and the two new skip controls are interactive.
- **Placeholder art is static and generic**: The default cover art is one fixed generic image, not
  derived from the currently active app's own icon or branding.
- **Skip availability is exactly what the session reports**: The widget reflects whatever the
  active session itself currently reports as available for skipping; it does not apply its own
  additional logic or policy on top of that.
- **No change to session selection**: This feature reuses the existing active-session selection
  rule from specs/001-media-session-widget unchanged (prefer playing, fall back to most-recently
  updated paused session, "no media session" only when none exist at all).
