# Implementation Plan: Media Session Widget (MVP)

**Branch**: `001-media-session-widget` | **Date**: 2026-08-23 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-media-session-widget/spec.md`

## Summary

A single-module Android app whose sole purpose is a 4x1 home-screen widget that shows and
toggles play/pause for whatever media session is currently active on the device, across any
app that publishes one. The app reads and controls sessions via the platform's
`MediaSessionManager`/`MediaController` APIs, which requires notification-listener access; a
minimal single-screen app checks that permission and deep-links to the exact system settings
screen to grant it. The widget itself also deep-links to that settings screen when tapped in
the ungranted state, so a user never has to open the app manually. No network calls, no local
persistence, no user accounts — state is read live from the system every time the widget is
displayed, and pushed to the widget the moment the system reports a change (event-driven, not
polled).

## Technical Context

**Language/Version**: Kotlin (latest stable), JVM target matching the current Android Gradle
Plugin's recommendation.

**Primary Dependencies**: Jetpack Glance for AppWidgets (`androidx.glance:glance-appwidget`) for
the widget UI; AndroidX Core-KTX. Platform APIs used directly (not a library dependency):
`android.media.session.MediaSessionManager`, `android.media.session.MediaController`,
`android.service.notification.NotificationListenerService`,
`android.appwidget.AppWidgetManager`. No DI framework, no networking library, no local database.

**Storage**: N/A — no persisted app data. Permission state and media-session state are both read
live from the system (`NotificationManager`/`MediaSessionManager`) on every widget update; nothing
is cached to disk.

**Testing**: JUnit for pure Kotlin unit tests of the parts that contain actual logic (the
active-session selection rule, and mapping session/permission state to one of the three widget
display states). Manual on-device verification for the widget's rendering, tap behavior, and the
settings deep link, per the constitution's requirement that widget behavior be verified on a real
device/emulator before a story is considered done — an automated Android instrumentation suite is
not justified at this scale (Simplicity & YAGNI).

**Target Platform**: Android phone home screen widget. `minSdk` 34 (Android 14) / `compileSdk` and
`targetSdk` at the latest stable Android SDK available at implementation time — set to match the
device this app will actually run on (confirmed: Android 14 or 15), so no backward-compatibility
branches for older OS versions are needed.

**Project Type**: Mobile app — single Gradle module (`app/`). No separate backend, no multi-module
split; nothing in this feature's scope justifies one (Simplicity & YAGNI).

**Performance Goals**: Widget reflects a permission or playback-state change within ~1 second of
the underlying system event being delivered to the app. Tap-to-visual-feedback on the widget
control feels immediate (no perceptible delay before the icon updates).

**Constraints**: Fully offline / on-device only — no network calls of any kind. No foreground
service. No periodic polling of any kind; all updates are event-driven, sourced from
`MediaController.Callback` and `NotificationListenerService` lifecycle/session callbacks, pushed
directly to the widget via `AppWidgetManager`/Glance's update APIs.

**Scale/Scope**: Single user, single device. One widget size (4x1). One app screen (permission
status + grant action). No settings, no history, no accounts.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Check | Result |
|---|---|---|
| I. Widget-Only Scope | App has exactly one screen, existing only to check/request the permission (FR-010); no other screens, navigation, or features. | PASS |
| II. System MediaSession Integration | Uses only `MediaSessionManager`/`MediaController`/`NotificationListenerService`; no app-specific integrations or scraping. | PASS |
| III. Minimal Permissions & Privacy | Only notification-listener access is requested; no network permission, no analytics, no data leaves the device. | PASS |
| IV. Simplicity & YAGNI | Single Gradle module, no DI framework, no local database, minSdk pinned to the one real target device — no speculative abstraction. | PASS |
| V. Reliable, Low-Overhead Updates | Purely event-driven via `MediaController.Callback`; no polling, no foreground service; explicit "no media" idle state (FR-006). | PASS |
| Feature Branch Workflow | This plan is being authored on branch `001-media-session-widget`, created before `spec.md` existed, per the git branching extension. | PASS |

No violations — Complexity Tracking table is not needed.

**Post-Phase 1 re-check**: `data-model.md` and the two `contracts/` documents introduce no new
component, dependency, or persistence beyond what Technical Context already declared — same
single module, same platform-API-only integration, same event-driven update path. All six rows
above still PASS unchanged.

## Project Structure

### Documentation (this feature)

```text
specs/001-media-session-widget/
├── plan.md              # This file
├── research.md           # Phase 0 output
├── data-model.md          # Phase 1 output
├── quickstart.md          # Phase 1 output
├── contracts/             # Phase 1 output
│   ├── widget-actions.md
│   └── system-integration.md
└── tasks.md               # Phase 2 output (/speckit-tasks — not created by this command)
```

### Source Code (repository root)

```text
app/
├── build.gradle.kts
├── src/
│   ├── main/
│   │   ├── AndroidManifest.xml         # NotificationListenerService + AppWidget receiver declarations
│   │   └── kotlin/de/simonwesthoff/mediawidget/
│   │       ├── MainActivity.kt          # Single screen: permission status + "grant access" action
│   │       ├── permission/
│   │       │   └── NotificationAccess.kt        # Checks + deep-links to the listener-access settings screen
│   │       ├── media/
│   │       │   ├── MediaSessionListenerService.kt  # NotificationListenerService; owns MediaController.Callback registrations
│   │       │   └── ActiveSessionSelector.kt        # Pure logic: which session to display/control (see data-model.md)
│   │       └── widget/
│   │           ├── MediaWidget.kt               # GlanceAppWidget: 4x1 layout, renders the 3 display states
│   │           └── MediaWidgetReceiver.kt        # GlanceAppWidgetReceiver
│   └── test/
│       └── kotlin/de/simonwesthoff/mediawidget/
│           ├── ActiveSessionSelectorTest.kt
│           └── WidgetStateMappingTest.kt
├── src/androidTest/                      # present but intentionally minimal for this release
build.gradle.kts
settings.gradle.kts
gradle/
```

**Implementation note**: the project was scaffolded from Android Studio's own "Empty Activity"
template rather than hand-authored, and uses `java/` (not `kotlin/`) as the Kotlin source-root
directory name — that's standard Android Gradle convention; the paths below reflect what was
actually built.

**Structure Decision**: Single top-level `app/` Gradle module at the repository root — this is
the entire product (Widget-Only Scope), so a multi-module split (e.g., separating a "core" library
from an "app" shell) would be pure ceremony at this scale. Package root
`de.simonwesthoff.mediawidget` is an arbitrary personal namespace choice (no owned domain exists
to reverse); it is only an application ID and can be changed later at negligible cost if desired.

## Complexity Tracking

*No entries — Constitution Check reported no violations.*
