# Quickstart: Validating the Media Session Widget (MVP)

This is a manual, on-device validation guide — per `plan.md`'s Testing approach, widget rendering
and system-integration behavior are verified on a real device/emulator, not through an automated
UI test suite. Automated coverage is limited to the pure logic in `data-model.md`
(`ActiveSessionSelector`, the display-state mapping); run that with the standard JUnit task
(e.g. `./gradlew test`) before doing the manual pass below.

## Prerequisites

- An Android 14+ device or emulator (per `plan.md` Technical Context).
- The app built and installed (`./gradlew installDebug`, or run from Android Studio).
- At least one media app installed that can actually play something (e.g. any music/podcast app)
  so there's a real session to observe.
- Notification-listener access for this app **not yet granted**, to start from a clean state —
  revoke it first if a previous install left it granted (Settings → Apps → Special app access →
  Notification access).

## Scenario A — User Story 2: permission onboarding (P2, validate first — it's the prerequisite for A/B below)

1. Launch the app. **Expect**: it clearly states access is not granted and offers a way to grant it.
2. Tap the grant action. **Expect**: the system's notification-access list opens directly (not a
   generic Settings screen) — confirms `contracts/system-integration.md` §Permission grant deep link.
3. Back out without enabling anything, return to the app. **Expect**: no crash; app still shows the
   not-granted state (spec.md Edge Cases).
4. Add the widget to the home screen (still not granted). **Expect**: widget shows
   "grant permissions to see media".
5. Tap the widget. **Expect**: same settings screen opens directly, without the app being opened
   first — confirms FR-008.
6. In settings, enable notification access for this app. Return to the home screen.
7. **Expect**: within about a second, the widget updates away from the permission prompt — confirms
   FR-009 and User Story 2 Acceptance Scenario 5.

## Scenario B — User Story 1: playback control

1. With permission already granted (from Scenario A), start playback in any media app.
2. **Expect**: the widget shows a "playing" control (pause icon) within about a second.
3. Tap the widget. **Expect**: playback pauses in the source app, and the widget's icon flips to
   "play" — confirms FR-005 and User Story 1 Acceptance Scenario 2.
4. Tap again. **Expect**: playback resumes, icon flips back — confirms Acceptance Scenario 3.
5. Repeat with a second, different media app to confirm the control is genuinely app-agnostic
   (constitution Principle II) rather than hardcoded to one player.

## Scenario C — User Story 3: no-media state

1. Stop/close playback in every media app so nothing is active anywhere on the device.
2. **Expect**: the widget shows "no media session" (not a stale control, not blank) — confirms FR-006.
3. Start playback again in any app. **Expect**: the widget transitions back to the play/pause
   control — confirms User Story 3 Acceptance Scenario 2.

## Scenario D — Edge cases (spec.md Edge Cases)

1. **Revoke while active**: with the widget showing a working play/pause control, revoke
   notification access in Settings. **Expect**: widget falls back to
   "grant permissions to see media" (not a frozen or broken control).
2. **Multiple simultaneous sessions**: start playback in App A, then start a different session in
   App B without stopping A (e.g. a podcast paused in A, music playing in B). **Expect**: the widget
   reflects whichever session is actively playing (`data-model.md` Selection Rule), and toggling it
   controls that same session, not the other one.
3. **Device restart**: reboot the device with the widget already placed and permission granted.
   **Expect**: after unlocking, the widget recovers its correct state without needing to be
   removed and re-added — confirms FR-009's restart clause.
4. **Multiple widget instances**: place a second instance of the widget on the home screen.
   **Expect**: both instances show the same state and toggling one is reflected in the other on
   its next update.

## Success criteria mapping

Every scenario above ties back to a `spec.md` Success Criteria item:

- SC-001 ← Scenario B steps 3-4 (single-tap toggle, no app opened)
- SC-002 ← Scenario A steps 1-7 (3 taps: widget/app prompt → grant in settings → return)
- SC-003 ← Scenarios A, B, C together (all three display states observed, never blank/stale)
- SC-004 ← Scenario B steps 3-4 and Scenario D.1 (displayed control always matches real state)
