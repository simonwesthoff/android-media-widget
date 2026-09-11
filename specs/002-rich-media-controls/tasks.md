---

description: "Task list template for feature implementation"
---

# Tasks: Rich Media Controls

**Input**: Design documents from `/specs/002-rich-media-controls/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md (all present)

**Tests**: Not explicitly requested beyond the existing pure-logic unit test
(`WidgetStateMappingTest`), which this feature extends rather than adding new test files to —
consistent with specs/001-media-session-widget's established scope (the new extraction logic —
`MediaMetadata` parsing, bitmap downscaling — is thin Android-framework usage, verified manually,
not unit tested, matching the prior decision not to expand automated coverage beyond the two
genuinely pure-logic units).

**Organization**: There is no Setup phase in this feature — unlike specs/001-media-session-widget,
this extends an existing, already-buildable project rather than scaffolding a new one. Phase 1
(Foundational) carries the full data-pipeline extension (new fields, extraction, the new
`onMetadataChanged` callback, and the new layout skeleton) because every user story needs that
pipeline in place before it can render or be tested independently — exactly the same shape of
tension already documented in 001's tasks.md. Each user story phase then adds the specific
rendering/interaction that is its own distinct value.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- File paths are relative to the repository root, in the existing single module from
  specs/001-media-session-widget (`app/src/main/java/de/simonwesthoff/mediawidget/...`)

---

## Phase 1: Foundational (Blocking Prerequisites)

**Purpose**: Extend the data pipeline (extraction → `ActiveMediaSession` → `WidgetDisplayState`)
with the new fields, and replace the `PlaybackControl` branch's rendering with the new layout
skeleton. `NoMedia`/`PermissionNeeded` rendering is untouched throughout (spec.md FR-009).

**⚠️ CRITICAL**: No user story task can start until this phase is complete.

- [X] T001 [P] Add five new vector drawables — `ic_default_album_art`, `ic_skip_previous`,
  `ic_play`, `ic_pause`, `ic_skip_next` — in `app/src/main/res/drawable/`, per research.md #6.
- [X] T002 [P] Add new string resources to `app/src/main/res/values/strings.xml`:
  `widget_unknown_title` ("Unknown Title"), `widget_unknown_artist` ("Unknown Artist"), and
  content descriptions for the album art image and the previous/next controls.
- [X] T003 Extend `ActiveMediaSession` with `title: String?`, `artist: String?`,
  `coverArt: Bitmap?`, `canSkipToPrevious: Boolean`, `canSkipToNext: Boolean` (no defaults — every
  call site must be explicit) in
  `app/src/main/java/de/simonwesthoff/mediawidget/media/ActiveMediaSession.kt` per data-model.md.
- [X] T004 Extend `WidgetDisplayState.PlaybackControl` with the same five fields in
  `app/src/main/java/de/simonwesthoff/mediawidget/widget/WidgetDisplayState.kt` per data-model.md.
  Depends on T003.
- [X] T005 Update `WidgetStateMapping.mapState` to copy the five new fields straight from the
  selected `ActiveMediaSession` into `PlaybackControl` (no transformation — fallback resolution
  happens at render time, not here) in
  `app/src/main/java/de/simonwesthoff/mediawidget/widget/WidgetStateMapping.kt`. Depends on T003,
  T004.
- [X] T006 Update `WidgetStateMappingTest.kt` to construct `ActiveMediaSession`/`PlaybackControl`
  with the new required fields and assert they pass through unchanged, in
  `app/src/test/java/de/simonwesthoff/mediawidget/widget/WidgetStateMappingTest.kt`. Depends on
  T005.
- [X] T007 Extend `MediaController.toActiveMediaSessionOrNull()` to extract `title`
  (`DISPLAY_TITLE` → `TITLE`), `artist` (`ARTIST` → `ALBUM_ARTIST`) with blank-or-absent both
  normalized to `null`, and `canSkipToPrevious`/`canSkipToNext` from
  `PlaybackState.actions` (`ACTION_SKIP_TO_PREVIOUS`/`ACTION_SKIP_TO_NEXT`) — in
  `app/src/main/java/de/simonwesthoff/mediawidget/media/MediaSessionListenerService.kt` per
  research.md #2, #3 and `contracts/system-integration.md` §Track metadata read /
  §Skip-availability read. Depends on T003.
- [X] T008 Extend the same extraction to read `coverArt` (`ALBUM_ART` → `ART`), downscaling any
  non-null bitmap via `ThumbnailUtils.extractThumbnail(bitmap, 128, 128)` before it reaches
  `ActiveMediaSession`, per research.md #5 and `contracts/system-integration.md` §Bitmap
  downscaling. Depends on T007 (same file/function).
- [X] T009 Add `onMetadataChanged(metadata: MediaMetadata?)` to `MediaSessionListenerService`'s
  existing `MediaController.Callback`, wired to the same recompute-and-render path as
  `onPlaybackStateChanged` — per research.md #4 and `contracts/system-integration.md` §Metadata
  change notification (the easy-to-miss piece: without this, track changes within an unbroken
  play state never update the widget's displayed art/title/artist). Depends on T007, T008 (same
  file).
- [X] T010 Replace the `PlaybackControl` branch's rendering in `MediaWidgetContent` with the new
  layout skeleton — a `Row` with the cover art square on the left and a `Column` on the right
  split into a top text section and a bottom button-row section (per spec.md FR-011) — leaving
  the top/bottom sections empty placeholders for now. The `NoMedia`/`PermissionNeeded` branches'
  existing rendering is untouched. In
  `app/src/main/java/de/simonwesthoff/mediawidget/widget/MediaWidget.kt`. Depends on T004.

**Checkpoint**: App compiles; `NoMedia`/`PermissionNeeded` states render exactly as before;
`PlaybackControl` shows the new left-square + right-split structure with empty sections — the full
data pipeline is wired end to end, ready for each story to fill in its part.

---

## Phase 2: User Story 1 - See what's currently playing at a glance (Priority: P1) 🎯 MVP of this feature

**Goal**: Cover art, title, and artist are shown correctly and update live as the active session or
track changes.

**Independent Test**: Per spec.md — play a track with rich metadata, verify all three display
correctly; change track/session and verify the display updates to match.

### Implementation for User Story 1

- [X] T011 [US1] Render the cover art square: `Image(ImageProvider(coverArt), ...)` when non-null,
  else `Image(ImageProvider(R.drawable.ic_default_album_art), ...)`, in the left section of the
  `Row` from T010, in `MediaWidget.kt`. Depends on T010, T008.
- [X] T012 [US1] Render title and artist as two `Text` composables in the top section of the right
  `Column` from T010, each independently resolving its own fallback
  (`title ?: getString(R.string.widget_unknown_title)`, likewise for artist) — per data-model.md's
  rendering-time fallback resolution table — in `MediaWidget.kt`. Depends on T010, T007.

**Checkpoint**: `quickstart.md` Scenario E passes end-to-end.

---

## Phase 3: User Story 2 - Skip to the next or previous track (Priority: P2)

**Goal**: Prev/play-pause/next appear as a row of icon buttons; each skip control is independently
enabled or disabled based on the active session's real capability, both functionally (tap has no
effect when disabled) and visually (muted tint).

**Independent Test**: Per spec.md — tap next/previous on a session that supports both and confirm
the source app responds and the widget updates; on a session missing one direction, confirm that
control is visibly disabled and inert.

### Implementation for User Story 2

- [X] T013 [P] [US2] Implement `SkipToPreviousAction` (Glance `ActionCallback`), mirroring the
  existing `TogglePlaybackAction`'s shape — re-resolves the active controller at execution time via
  `MediaSessionListenerService.resolveActiveController()` and calls
  `transportControls.skipToPrevious()` — in
  `app/src/main/java/de/simonwesthoff/mediawidget/widget/SkipToPreviousAction.kt` per
  `contracts/widget-actions.md` §Skip to previous.
- [X] T014 [P] [US2] Implement `SkipToNextAction` analogously, calling
  `transportControls.skipToNext()`, in
  `app/src/main/java/de/simonwesthoff/mediawidget/widget/SkipToNextAction.kt` per
  `contracts/widget-actions.md` §Skip to next.
- [X] T015 [US2] Render the bottom button row in the right `Column` from T010: previous, play/pause,
  next icon buttons left-to-right. Play/pause always attaches `actionRunCallback<TogglePlaybackAction>()`
  (unchanged action, new icon-based appearance replacing the old text label). Each skip control
  attaches `actionRunCallback<SkipToPreviousAction>()`/`<SkipToNextAction>()` and a full-emphasis
  tint (`ColorFilter.tint(GlanceTheme.colors.onBackground)`) only when its
  `canSkipToPrevious`/`canSkipToNext` is `true`; when `false`, no clickable modifier is attached and
  the icon uses a muted tint (`ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant)`) — per
  research.md #7, #8. In `MediaWidget.kt`. Depends on T010, T013, T014.

**Checkpoint**: `quickstart.md` Scenario F passes end-to-end.

---

## Phase 4: User Story 3 - Sensible fallbacks when track information is incomplete (Priority: P3)

**Goal**: Missing title/artist already show their fallback text (delivered by US1's per-field
resolution in T012) and missing cover art already shows the placeholder (delivered by US1's T011).
This story's remaining distinct value is hardening the one path not yet made safe: a cover art
bitmap that's present but fails to decode/downscale.

**Independent Test**: Per spec.md — play content missing one or more of title/artist/cover art and
confirm the correct fallback appears for exactly the missing piece(s), while provided fields still
show their real values.

### Implementation for User Story 3

- [X] T016 [US3] Wrap the `ThumbnailUtils.extractThumbnail` call from T008 so that any exception
  (corrupt or degenerate embedded bitmap) is caught and treated as "no cover art" (`coverArt =
  null`), never propagated as a crash — per spec.md Edge Cases ("cover art reported but fails to
  load") and `contracts/system-integration.md` §Bitmap downscaling. In
  `MediaSessionListenerService.kt`. Depends on T008.

**Checkpoint**: `quickstart.md` Scenario G passes; combined with US1's per-field resolution, all of
Scenario G's partial-metadata cases are covered.

---

## Phase 5: Polish & Cross-Cutting Concerns

- [X] T017 [P] Run `./gradlew test` and confirm `WidgetStateMappingTest` (updated) and
  `ActiveSessionSelectorTest` (unchanged — selection logic untouched by this feature) both pass.
- [ ] T018 Execute `quickstart.md` Scenarios E-H manually on an Android 14/15 device and record
  results against each mapped Success Criterion (SC-001 through SC-004).
- [X] T019 [P] Update `README.md`'s "First run" section to mention cover art, title/artist, and
  skip controls alongside the existing play/pause description.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Foundational (Phase 1)**: No dependencies (extends the already-built 001 codebase) — BLOCKS
  all user stories.
- **User Story 1 (Phase 2)**: Depends on Foundational only.
- **User Story 2 (Phase 3)**: Depends on Foundational only. Independent of US1 — T015 edits the
  same `MediaWidget.kt` file as T011/T012 but a different part of it (bottom section vs. top
  section); do US1's T011/T012 before US2's T015 if working them concurrently, to avoid a merge
  conflict (not a logical dependency).
- **User Story 3 (Phase 4)**: Depends on Foundational (T008) only — not on US1 or US2, though its
  value is best appreciated once US1's rendering (T011) is in place to see the fallback in context.
- **Polish (Phase 5)**: Depends on whichever stories are in scope being done.

### Parallel Opportunities

- Foundational: T001, T002 in parallel with each other and with T003 (different files); T007→T008→T009
  are sequential (same function/file); T010 waits on T004.
- Once Foundational is done: US1 (T011, T012) and US2 (T013, T014 in parallel with each other, then
  T015) can proceed in parallel as stories, sequentially in priority order for a single developer
  (P1 → P2 → P3), same as specs/001-media-session-widget's approach.

---

## Parallel Example: Foundational Phase

```bash
# After nothing (first tasks in this feature):
Task: "Add five new vector drawables in app/src/main/res/drawable/"
Task: "Add new string resources to app/src/main/res/values/strings.xml"
Task: "Extend ActiveMediaSession with the five new fields"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Foundational (blocks everything).
2. Complete Phase 2: User Story 1.
3. **STOP and VALIDATE**: run `quickstart.md` Scenario E — cover art/title/artist display and
   update correctly. This alone is a meaningfully shippable increment on top of
   specs/001-media-session-widget's play/pause-only widget.

### Incremental Delivery

1. Foundational → data pipeline wired, layout skeleton in place (no visible change to existing
   states, `PlaybackControl` shows empty new-layout sections).
2. + User Story 1 → "at a glance" info display (Scenario E).
3. + User Story 2 → skip controls, correctly enabled/disabled (Scenario F).
4. + User Story 3 → cover art decode-failure hardened (Scenario G's last gap closed).
5. + Polish → unit tests confirmed green, full manual pass, README updated.

---

## Notes

- [P] tasks touch different files with no incomplete dependency between them.
- T011/T012 (US1) and T015 (US2) all edit `MediaWidget.kt` — different sections of the same
  composable; do US1 before US2 if working both concurrently, to avoid a merge conflict.
- Commit after each task or logical group, on branch `002-rich-media-controls` (per the
  constitution's Feature Branch Workflow).
- Stop at any Checkpoint to validate a story independently before moving to the next.
