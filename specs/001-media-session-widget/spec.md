# Feature Specification: Media Session Widget (MVP)

**Feature Branch**: N/A — no branching hook configured; developed directly on `main`

**Created**: 2026-08-23

**Status**: Draft

**Input**: User description: "A basic app that asks for the necessary permissions to see other apps' media sessions if not yet given. This shall be done by a deep link to the settings, where the necessary permissions can be given. The app shall feature a widget that can be put on the home screen of the android device. For now, it shall only feature a 4x1 widget with a play/pause button that plays or pauses the currently ongoing media session. If there is no media session, then the widget shall display the text "no media session". If the widget is put on the home screen without the necessary permissions, then it shall display the text "grant permissions to see media" and when clicked, then the settings shall be opened where the necessary permissions can be set."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Control current playback from the home screen (Priority: P1)

As the device owner, with the necessary permission already granted, I want a play/pause control on my home screen so I can play or pause whatever is currently playing in any app, without unlocking into that app.

**Why this priority**: This is the entire reason the product exists — everything else exists to get the user to this moment.

**Independent Test**: With permission already granted and a media session currently playing in some app, place the widget on the home screen. Verify it shows a control matching the current playback state, tap it, and verify the actual playback toggles and the control updates to match.

**Acceptance Scenarios**:

1. **Given** permission is granted and a media session is currently playing, **When** the widget is displayed, **Then** it shows a control indicating "playing" (i.e., an option to pause).
2. **Given** the widget indicates media is playing, **When** the user taps the control, **Then** the active media session pauses and the widget updates to indicate "paused" (i.e., an option to play).
3. **Given** permission is granted and a media session is currently paused, **When** the widget is displayed, **Then** it shows a control indicating "paused"; **When** the user taps it, **Then** playback resumes and the widget updates to indicate "playing".

---

### User Story 2 - Grant permission to enable media control (Priority: P2)

As a first-time user, I want to be taken directly to the correct system setting for allowing this app to see and control other apps' media sessions — whether I get there from the app or from the widget itself — so I can start using the widget without hunting through settings on my own.

**Why this priority**: Required before User Story 1 can work at all, but it is a one-time setup step rather than the recurring value the product delivers, so it ranks below the core control experience.

**Independent Test**: Without granting the permission, open the app and verify it clearly indicates the permission is missing and offers a way to grant it that opens the correct system settings screen directly. Separately, place the widget on the home screen without granting the permission, verify it shows a prompt, tap it, and verify it opens the same settings screen directly. Grant the permission and verify both the app and the widget reflect the granted state afterward.

**Acceptance Scenarios**:

1. **Given** the permission has not been granted, **When** the user opens the app, **Then** the app clearly indicates the permission is missing and offers a way to grant it.
2. **Given** the permission has not been granted, **When** the user chooses to grant it from within the app, **Then** the relevant system settings screen opens directly (not a general settings menu the user must navigate from).
3. **Given** the widget is on the home screen and the permission has not been granted, **When** the widget is displayed, **Then** it shows the text "grant permissions to see media".
4. **Given** the widget is showing "grant permissions to see media", **When** the user taps it, **Then** the relevant system settings screen opens directly, without requiring the user to open the app first.
5. **Given** the user has just granted the permission in system settings and returns to the app or home screen, **Then** the app and widget both reflect the permission as granted.

---

### User Story 3 - See a clear "nothing playing" state (Priority: P3)

As a user, when nothing is currently playing anywhere on my device, I want the widget to plainly say so, so I don't mistake a stale or blank control for a working one.

**Why this priority**: A correctness/trust detail that prevents confusion once the core control (User Story 1) and setup (User Story 2) already work; the product is still usable without this being perfect on day one.

**Independent Test**: With permission granted and no media session active anywhere on the device, view the widget and verify it displays "no media session" rather than a stale or non-functional control. Then start playback in any app and verify the widget updates to the play/pause control.

**Acceptance Scenarios**:

1. **Given** permission is granted and no app currently has an active media session, **When** the widget is displayed, **Then** it shows the text "no media session".
2. **Given** the widget is showing "no media session" and the user starts playing media in any app, **When** the widget is next displayed, **Then** it updates to show the play/pause control reflecting that session.

---

### Edge Cases

- What happens when the user revokes the permission after it was previously granted, while the widget is already on the home screen? The widget MUST fall back to the "grant permissions to see media" prompt rather than continuing to show stale or non-functional controls.
- What happens when more than one app has an active media session at the same time (e.g., a paused podcast and a playing song)? See Assumptions for the selection rule.
- What happens when the user taps "grant permissions to see media" but backs out of system settings without granting it? The widget MUST remain in the "grant permissions to see media" state with no error or crash.
- What happens if the widget is added to the home screen before the app has ever been opened? The widget MUST still correctly detect the permission and media state and behave per User Story 2 / User Story 3 without requiring the app to be launched first.
- What happens when the device restarts? The widget MUST recover its correct state (permission / no-media / play-pause) without requiring the user to remove and re-add it.
- What happens if the same widget is placed on the home screen more than once? Each instance MUST independently reflect and control the same underlying system media state.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The app MUST be able to determine whether it currently has the permission needed to see and control other apps' media sessions.
- **FR-002**: The app MUST offer the user a way to grant that permission that opens the specific system settings screen for it directly, not a general settings menu.
- **FR-003**: The system MUST support placing a widget on the home screen sized 4 grid cells wide by 1 grid cell tall.
- **FR-004**: When permission is granted and a media session is currently active, the widget MUST display a control reflecting whether that session is playing or paused.
- **FR-005**: Tapping the play/pause control MUST toggle the state of the currently active media session (pause it if playing, resume it if paused).
- **FR-006**: When permission is granted and no media session is currently active, the widget MUST display the text "no media session" and MUST NOT display a play/pause control.
- **FR-007**: When the required permission has not been granted, the widget MUST display the text "grant permissions to see media" and MUST NOT display a play/pause control.
- **FR-008**: Tapping the widget while the required permission has not been granted MUST open the system settings screen where the permission can be granted, without requiring the user to open the app first.
- **FR-009**: The widget MUST reflect the current permission state and, when granted, the current media session state, each time the user views it — including after permission is granted or revoked, after playback starts/stops/toggles elsewhere, and after a device restart — without requiring the user to manually remove and re-add the widget.
- **FR-010**: The app's own screen(s) MUST be limited to what is needed to check and request the permission described above; no other features are in scope for this release.

### Key Entities

- **Permission State**: Whether the app has been granted access to see and control other apps' media sessions. Two states: granted or not granted.
- **Media Session**: An app's currently active audio/video playback, including whether it is playing or paused, and which app owns it.
- **Home Screen Widget**: The 4x1 on-screen control surface. At any time it is in exactly one of three states: permission-needed, no-media, or play/pause-control.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A user with permission already granted can toggle playback of whatever is currently playing directly from the home screen in a single tap, without opening any app.
- **SC-002**: A first-time user can go from "widget shows a permission prompt" to "widget shows a working play/pause control" in 3 taps or fewer (e.g., tap the widget's prompt, grant access in settings, return to the home screen).
- **SC-003**: At any time the widget is viewed, it shows exactly one of three well-defined states — a working play/pause control, "no media session", or "grant permissions to see media" — never a blank, frozen, or non-descriptive display.
- **SC-004**: Every time playback is toggled via the widget, the control's displayed state (play vs. pause) matches the actual resulting playback state.

## Assumptions

- **Single active session, tie-break by "currently playing"**: When more than one app reports an active media session at the same time, the widget controls whichever is actively playing (tie-break: the most recently started or updated one, if several are playing simultaneously). If none of them are currently playing but at least one exists in a paused state, the widget controls the most recently updated paused one instead — so it can be resumed, per User Story 1 Acceptance Scenario 3 — rather than falling back to "no media session". "No media session" is reserved for when no app has any session at all. No user-facing session picker is in scope for this release.
- **Minimal app scope**: The app itself is limited to checking and requesting the media-session permission (per the project's widget-only-scope principle); it has no other screens, settings, or features in this release.
- **Home screen only**: The widget targets the standard home screen surface only; lock screen placement is out of scope (and unsupported on current Android versions).
- **No account/setup beyond the permission**: Beyond granting the one system permission, no sign-in, configuration, or additional setup is required to use the widget.
- **Widget is non-interactive with respect to "no media" state**: When showing "no media session", tapping the widget has no defined action in this release (no app launch required).
- **Multiple widget instances allowed**: The user may place more than one instance of the widget on the home screen; all instances reflect and control the same underlying system-wide media state.
