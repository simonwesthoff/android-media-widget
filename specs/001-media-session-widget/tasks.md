---

description: "Task list template for feature implementation"
---

# Tasks: Media Session Widget (MVP)

**Input**: Design documents from `/specs/001-media-session-widget/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md (all present)

**Tests**: Not explicitly requested in the spec beyond the two pure-logic units the plan calls out
(`research.md` §7). Included below, scoped to just those two units — no broader test suite.

**Organization**: Tasks are grouped by user story (spec.md P1/P2/P3) so each can be delivered and
validated independently once the shared Foundational phase is complete. Because this feature is a
single small pipeline (one background service → one pure selection/mapping layer → one widget
composable), Foundational necessarily carries the full data pipeline and the widget's static
rendering shell (it must compile and render *something* correct for every state before any story
can be tested); each user story phase then adds the interactive behavior that is actually its
distinct value — see each phase's Goal.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: Maps the task to spec.md's US1 / US2 / US3
- File paths are relative to the repository root

## Path Conventions

Single Android Gradle module at the repository root, package `de.simonwesthoff.mediawidget`, per
`plan.md`'s Project Structure:

```text
app/src/main/java/de/simonwesthoff/mediawidget/{MainActivity.kt, permission/, media/, widget/}
app/src/main/AndroidManifest.xml, app/src/main/res/xml/
app/src/test/java/de/simonwesthoff/mediawidget/{media/, widget/}
```

(Implementation note: the project was scaffolded from Android Studio's own "Empty Activity"
template, which uses `java/` as the Kotlin source-root directory name — standard Android Gradle
convention. Functionally identical to the `kotlin/` naming in `plan.md`; only the folder name
differs.)

---

## Phase 1: Setup

**Purpose**: A buildable, empty Android app matching plan.md's Technical Context.

- [X] T001 Create the Android Gradle project structure per plan.md: `settings.gradle.kts`, root
  `build.gradle.kts`, Gradle wrapper, and `app/build.gradle.kts` with `minSdk` 34,
  `compileSdk`/`targetSdk` at the latest stable, Kotlin, and the
  `androidx.glance:glance-appwidget` + `androidx.core:core-ktx` dependencies.
- [X] T002 [P] Create `app/src/main/AndroidManifest.xml` with the `<application>` block and default
  theme/launcher-icon resources (`app/src/main/res/values/themes.xml`,
  `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`) — enough for an empty installable app to
  build.
- [X] T003 [P] Configure Kotlin lint in `app/build.gradle.kts` (AGP's built-in `lint {}` block) and
  add a root `.editorconfig` for consistent Kotlin formatting.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: The full data pipeline (permission check → session selection → display-state mapping
→ background listener → static widget rendering) that every user story depends on.

**⚠️ CRITICAL**: No user story task can start until this phase is complete.

- [X] T004 [P] Implement `NotificationAccess.kt` — `isGranted(context)` via
  `NotificationManagerCompat.getEnabledListenerPackages` and `settingsIntent()` returning
  `Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)` — in
  `app/src/main/kotlin/de/simonwesthoff/mediawidget/permission/NotificationAccess.kt`. See
  `contracts/system-integration.md` §Permission check / §Permission grant deep link.
- [X] T005 [P] Implement the `ActiveMediaSession` data class (`ownerPackageName`, `isPlaying`,
  `lastPositionUpdateTime`) in
  `app/src/main/kotlin/de/simonwesthoff/mediawidget/media/ActiveMediaSession.kt` per
  `data-model.md` §ActiveMediaSession.
- [X] T006 [P] Implement the `WidgetDisplayState` sealed interface (`PermissionNeeded`, `NoMedia`,
  `PlaybackControl(isPlaying: Boolean)`) in
  `app/src/main/kotlin/de/simonwesthoff/mediawidget/widget/WidgetDisplayState.kt` per
  `data-model.md` §WidgetDisplayState.
- [X] T007 Implement `ActiveSessionSelector.kt` (pure function: from a list of controllers/sessions,
  prefer `STATE_PLAYING`, tie-break by `lastPositionUpdateTime`, else no active session) in
  `app/src/main/kotlin/de/simonwesthoff/mediawidget/media/ActiveSessionSelector.kt` per
  `data-model.md` Selection Rule. Depends on T005.
- [X] T008 Implement `WidgetStateMapping.kt` (`mapState(permission, session): WidgetDisplayState`
  pure function) in
  `app/src/main/kotlin/de/simonwesthoff/mediawidget/widget/WidgetStateMapping.kt` per
  `data-model.md` Mapping rule. Depends on T004, T005, T006.
- [X] T009 [P] Unit test `ActiveSessionSelectorTest.kt` covering: single playing session; multiple
  playing sessions (tie-break by most recent); only paused/stopped sessions present → no active
  session; empty session list → no active session — in
  `app/src/test/kotlin/de/simonwesthoff/mediawidget/media/ActiveSessionSelectorTest.kt`. Depends
  on T007.
- [X] T010 [P] Unit test `WidgetStateMappingTest.kt` covering all three mapping branches
  (not-granted → `PermissionNeeded`; granted + no session → `NoMedia`; granted + session →
  `PlaybackControl` with matching `isPlaying`) in
  `app/src/test/kotlin/de/simonwesthoff/mediawidget/widget/WidgetStateMappingTest.kt`. Depends on
  T008.
- [X] T011 [P] Create `app/src/main/res/xml/media_widget_info.xml` (`AppWidgetProviderInfo`: 4x1
  minimum size, `resizeMode`, `targetCellWidth`/`targetCellHeight`) per spec.md FR-003.
- [X] T012 Declare `MediaSessionListenerService` in `app/src/main/AndroidManifest.xml`
  (`BIND_NOTIFICATION_LISTENER_SERVICE` permission + `NotificationListenerService` intent-filter)
  per `contracts/system-integration.md` §Notification listener service. Depends on T002.
- [X] T013 Declare `MediaWidgetReceiver` in `app/src/main/AndroidManifest.xml` (`<receiver>` +
  `meta-data` pointing at `media_widget_info.xml`). Depends on T011, T012 (same file, after T012).
- [X] T014 Implement `MediaSessionListenerService.kt` (extends `NotificationListenerService`):
  `onListenerConnected`/`onListenerDisconnected`, calls `getActiveSessions`, holds the current
  session list, and exposes a recompute path that runs `ActiveSessionSelector` +
  `WidgetStateMapping` and pushes a Glance widget update — in
  `app/src/main/kotlin/de/simonwesthoff/mediawidget/media/MediaSessionListenerService.kt` per
  `contracts/system-integration.md` §Active session enumeration + change notification. Event
  wiring (which callbacks call this recompute path) is added in Phase 3 (T018, T019). Depends on
  T004, T007, T008, T012.
- [X] T015 Implement `MediaWidgetReceiver.kt` (`GlanceAppWidgetReceiver`) and `MediaWidget.kt`
  (`GlanceAppWidget`): an exhaustive composable rendering each `WidgetDisplayState` variant's
  correct text/icon per `data-model.md` §WidgetDisplayState (no tap actions wired yet) — in
  `app/src/main/kotlin/de/simonwesthoff/mediawidget/widget/{MediaWidgetReceiver.kt, MediaWidget.kt}`.
  Depends on T006, T008, T013.

**Checkpoint**: App installs; the widget can be placed on the home screen and shows correct text
for whichever state `WidgetStateMapping` currently computes (verifiable by toggling notification
access in Settings), but nothing is tappable yet.

---

## Phase 3: User Story 1 - Control current playback from the home screen (Priority: P1) 🎯 MVP

**Goal**: With permission already granted (via Settings, app screen not required for this story),
tapping the widget toggles playback of whatever is currently playing, and the icon always matches
the real state.

**Independent Test**: Per spec.md — grant permission via Settings, play something, verify the
widget shows "playing", tap it, verify the source app pauses and the icon flips, tap again, verify
it resumes.

### Implementation for User Story 1

- [X] T016 [US1] Implement `TogglePlaybackAction` (Glance `ActionCallback`) — re-resolves the
  current active session at execution time (not a stale render-time value) via
  `MediaSessionListenerService`'s current session list + `ActiveSessionSelector`, then calls
  `transportControls.pause()` if playing or `.play()` if not — in
  `app/src/main/kotlin/de/simonwesthoff/mediawidget/widget/TogglePlaybackAction.kt` per
  `contracts/widget-actions.md` §Toggle playback. Depends on T007, T014, T015.
- [X] T017 [US1] Wire the `PlaybackControl` branch in `MediaWidget.kt` to show the play/pause icon
  matching `isPlaying` and attach `TogglePlaybackAction` as its click action. Depends on T015,
  T016.
- [X] T018 [US1] In `MediaSessionListenerService.kt`, register a `MediaController.Callback` on each
  active controller (`onPlaybackStateChanged`, `onSessionDestroyed`) that invokes the recompute path
  from T014, and unregister callbacks for controllers no longer active. Depends on T014.
- [X] T019 [US1] In `MediaSessionListenerService.kt`, register
  `MediaSessionManager.OnActiveSessionsChangedListener` to refresh the held session list and invoke
  the same recompute path from T014 whenever the session set itself changes. Depends on T014.

**Checkpoint**: `quickstart.md` Scenario B passes end-to-end (permission granted manually via
Settings beforehand).

---

## Phase 4: User Story 2 - Grant permission to enable media control (Priority: P2)

**Goal**: A user with no permission granted yet can get to a working widget entirely through
in-product guidance — from the app screen or directly from the widget — without hunting through
Settings on their own.

**Independent Test**: Per spec.md — open the app without permission granted, confirm it explains
the missing permission and its grant action opens the correct settings screen directly; separately,
place the ungranted widget, confirm it shows the prompt text and tapping it opens the same settings
screen without opening the app first; grant the permission and confirm both reflect it afterward.

### Implementation for User Story 2

- [X] T020 [P] [US2] Implement `MainActivity.kt` — single screen showing granted/not-granted status
  via `NotificationAccess.isGranted()` and a "Grant access" button shown only when not granted — in
  `app/src/main/kotlin/de/simonwesthoff/mediawidget/MainActivity.kt`. Depends on T004.
- [X] T021 [US2] Declare `MainActivity` as the launcher activity in
  `app/src/main/AndroidManifest.xml` (app label/icon, `LAUNCHER` intent-filter). Depends on T013,
  T020 (same manifest file, after T013).
- [X] T022 [US2] Wire `MainActivity`'s "Grant access" button to
  `NotificationAccess.settingsIntent()`. Depends on T004, T020.
- [X] T023 [US2] Wire the `PermissionNeeded` branch in `MediaWidget.kt` to attach
  `NotificationAccess.settingsIntent()` as its click action (opens settings directly, no app
  launch) per `contracts/widget-actions.md` §Open notification-listener settings. Depends on T004,
  T015.

**Checkpoint**: `quickstart.md` Scenario A passes end-to-end.

---

## Phase 5: User Story 3 - See a clear "nothing playing" state (Priority: P3)

**Goal**: When nothing is playing anywhere, the widget plainly says so rather than showing a stale
or broken control — and this holds even when other apps have *paused* (not playing) sessions open.

**Independent Test**: Per spec.md — with permission granted and nothing playing anywhere, confirm
the widget shows "no media session"; start playback and confirm it switches to the play/pause
control.

### Implementation for User Story 3

- [X] T024 [US3] Extend `ActiveSessionSelectorTest.kt` with the specific edge case from spec.md
  Edge Cases — a paused session exists but nothing is playing — asserting the selector still
  returns no active session (confirms `NoMedia` is what actually gets shown, not a stale paused
  control). Depends on T007, T009.
- [X] T025 [US3] Confirm the `NoMedia` branch in `MediaWidget.kt` has no click/action modifier
  attached (remove any container-level default action so tapping it truly does nothing, per
  spec.md Assumptions). Depends on T015.

**Checkpoint**: `quickstart.md` Scenario C passes; combined with US1 + US2, all four Scenario D
edge cases are exercisable.

---

## Phase 6: Polish & Cross-Cutting Concerns

- [X] T026 [P] Run `./gradlew test` and confirm `ActiveSessionSelectorTest` and
  `WidgetStateMappingTest` both pass.
- [ ] T027 Execute `quickstart.md` Scenarios A-D manually on an Android 14/15 device and record
  results against each mapped Success Criterion (SC-001 through SC-004).
- [X] T028 [P] Update `README.md` with build/install instructions (`./gradlew installDebug`,
  granting notification access, adding the widget to the home screen).

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies.
- **Foundational (Phase 2)**: Depends on Setup — BLOCKS all user stories.
- **User Story 1 (Phase 3)**: Depends on Foundational only. No dependency on US2/US3.
- **User Story 2 (Phase 4)**: Depends on Foundational only. Independent of US1/US3 (T021 shares a
  file with T013 but not with any US1/US3 task).
- **User Story 3 (Phase 5)**: Depends on Foundational only. T024 extends a file US1 doesn't touch
  (`ActiveSessionSelectorTest.kt`); T025 edits `MediaWidget.kt`, which US1's T017 also edits — do
  T017 before T025 if working the two stories concurrently, to avoid a merge conflict (not a
  logical dependency).
- **Polish (Phase 6)**: Depends on whichever stories are in scope for a given delivery being done.

### Parallel Opportunities

- Setup: T002 and T003 in parallel after T001.
- Foundational: T004, T005, T006 in parallel; then T007 and T009's later work; T009 and T010 in
  parallel once their respective implementation tasks land; T011 in parallel with the Kotlin-side
  Foundational tasks (different file, no shared dependency beyond T001/T002).
- Once Foundational is done, US1, US2, and US3 can be staffed in parallel (single-developer
  reality: work them sequentially in priority order P1 → P2 → P3, per Implementation Strategy
  below).

---

## Parallel Example: Foundational Phase

```bash
# After T001-T003 (Setup):
Task: "Implement NotificationAccess.kt in app/src/main/kotlin/de/simonwesthoff/mediawidget/permission/NotificationAccess.kt"
Task: "Implement ActiveMediaSession.kt in app/src/main/kotlin/de/simonwesthoff/mediawidget/media/ActiveMediaSession.kt"
Task: "Implement WidgetDisplayState.kt in app/src/main/kotlin/de/simonwesthoff/mediawidget/widget/WidgetDisplayState.kt"
Task: "Create app/src/main/res/xml/media_widget_info.xml"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup.
2. Complete Phase 2: Foundational (blocks everything).
3. Complete Phase 3: User Story 1.
4. **STOP and VALIDATE**: manually grant notification access via Settings (no app UI needed yet),
   run `quickstart.md` Scenario B.
5. This is a genuine, demoable MVP: a home-screen play/pause control that works for any app.

### Incremental Delivery

1. Setup + Foundational → shell installs and renders correct (non-interactive) state text.
2. + User Story 1 → working playback toggle (MVP, Scenario B).
3. + User Story 2 → in-product permission onboarding from both app and widget (Scenario A).
4. + User Story 3 → the "no media" edge case explicitly hardened and tested (Scenario C).
5. + Polish → automated unit tests confirmed green, full manual pass, README updated.

---

## Notes

- [P] tasks touch different files with no incomplete dependency between them.
- T017 (US1) and T023 (US2) and T025 (US3) all edit `MediaWidget.kt` — fine done sequentially in
  priority order as written above; a genuine merge conflict only arises if two are worked
  simultaneously by different people, in which case do them one at a time in that same order.
- Commit after each task or logical group, on branch `001-media-session-widget` (per the
  constitution's Feature Branch Workflow).
- Stop at any Checkpoint to validate a story independently before moving to the next.
