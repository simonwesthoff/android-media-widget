<!--
Sync Impact Report
- Version change: 1.0.0 → 1.1.0
- Modified principles: none
- Added sections:
  - Development Workflow: new "Feature Branch Workflow" requirement (every spec MUST be
    developed on its own dedicated git feature branch, never directly on main)
- Removed sections: none
- Templates requiring updates:
  - ✅ .specify/templates/plan-template.md (no branch-specific references — no edit needed)
  - ✅ .specify/templates/spec-template.md (Feature Branch field already exists in template)
  - ✅ .specify/templates/tasks-template.md (no branch-specific references)
  - ✅ .specify/extensions.yml / .specify/extensions/git (installed "Git Branching Workflow"
    extension enforces this via a mandatory before_specify hook — no edit needed, this IS the
    enforcement mechanism)
- Follow-up TODOs:
  - specs/001-media-session-widget was created before this amendment and before the git
    extension was installed; it is being moved onto its own `001-media-session-widget` branch
    as a one-time manual correction to bring it into compliance.

---

Sync Impact Report (previous)
- Version change: [TEMPLATE] → 1.0.0 (initial ratification)
- Modified principles: n/a (first concrete version, replacing placeholder template)
- Added sections:
  - I. Widget-Only Scope
  - II. System MediaSession Integration
  - III. Minimal Permissions & Privacy
  - IV. Simplicity & YAGNI (Single-User Scale)
  - V. Reliable, Low-Overhead Updates
  - Technical Constraints
  - Development Workflow
  - Governance
- Removed sections: none (template placeholders replaced with concrete content)
- Templates requiring updates:
  - ✅ .specify/templates/plan-template.md (Constitution Check section is generic, references this file — no edit needed)
  - ✅ .specify/templates/spec-template.md (no constitution-specific references)
  - ✅ .specify/templates/tasks-template.md (no constitution-specific references)
  - ✅ .claude/skills/speckit-*/SKILL.md (agent-agnostic, no project-specific references found)
- Follow-up TODOs: none
-->

# Android Media Widget Constitution

## Core Principles

### I. Widget-Only Scope
The product IS the homescreen widget. There is no companion app experience beyond
what is strictly required to configure and support the widget (e.g., a settings
screen if the widget needs one, or a minimal host Activity Android requires for a
widget provider). MUST NOT add screens, navigation, or features that exist only to
make the project "feel like a full app" (dashboards, history, library browsing,
account systems, etc.). If a feature does not make the widget itself better at
showing or controlling the current media session, it does not belong in this
project.

**Rationale**: This is a personal, single-purpose utility. Scope creep toward a
general media app duplicates functionality every media app on the device already
provides, and multiplies the maintenance and testing surface for no benefit.

### II. System MediaSession Integration
The widget MUST observe and control playback exclusively through Android's
platform media session APIs (`MediaSessionManager`, `MediaController`,
`MediaController.TransportControls`, and a `NotificationListenerService` where
required to enumerate active sessions). The widget MUST work with any app that
publishes a standard media session — it MUST NOT hardcode support for, or special-
case, a specific media player app. App-specific integrations (scraping a
particular app's UI, using a private/undocumented API) are forbidden.

**Rationale**: The whole value of the widget is being a universal control surface.
Coupling it to one app's internals breaks on app updates and defeats the purpose
stated in the README ("any app that is currently playing").

### III. Minimal Permissions & Privacy
The app MUST request only the Android permissions strictly necessary to read and
control media sessions (notably notification listener access) and MUST NOT
request network, analytics, advertising, or unrelated permissions. The app MUST
NOT transmit any data off the device — no analytics SDKs, no crash reporting
services that phone home, no network calls at all unless a future spec explicitly
requires one (e.g., fetching album art that isn't available locally) and the user
has approved that trade-off in the spec. All processing stays on-device.

**Rationale**: A widget that reads "what you're currently listening to" touches
sensitive personal data. Keeping it fully local and permission-minimal avoids
privacy risk and keeps the app trustworthy without needing a privacy policy or
external review.

### IV. Simplicity & YAGNI (Single-User Scale)
Build for one user on their own phone, not for a Play Store audience of unknown
size. MUST prefer the simplest implementation that correctly satisfies the current
spec: avoid speculative abstraction layers, plugin systems, multi-module Gradle
architecture, or dependency injection frameworks unless a concrete, current
requirement needs them. Three similar lines of code are preferable to a premature
abstraction. Configurability (themes, layouts, multiple widget sizes, etc.) is
only added when a spec asks for it, not preemptively.

**Rationale**: Over-engineering a hobby-scale widget slows down the only thing
that matters here — shipping something that works reliably on the author's own
homescreen — and adds surface area that has to be kept in sync with every future
change.

### V. Reliable, Low-Overhead Updates
The widget MUST update its displayed state promptly when the active media session
or its playback state changes, using event-driven callbacks
(`MediaController.Callback`) rather than polling on a timer. The widget MUST
degrade gracefully when no media session is active (e.g., show an empty/idle
state, not a crash or stale data) and MUST NOT keep the device awake or drain
battery through unnecessary wakeups, foreground services, or aggressive polling.

**Rationale**: A homescreen widget runs continuously on the user's primary
device; a widget that is janky, stale, or battery-hungry is worse than no widget
at all.

## Technical Constraints

- Target platform: Android homescreen widget (AppWidgetProvider / Glance or
  RemoteViews-based UI — chosen and recorded in the implementation plan, not
  here).
- Minimum supported Android version, language (Kotlin expected but not yet
  locked), and build tooling are decided in `/speckit-plan` for the first
  feature and then treated as fixed unless a spec explicitly changes them.
- No backend, no cloud sync, no multi-device support. Single device, single
  user, local-only.

## Development Workflow

- **Feature Branch Workflow**: Every feature spec MUST be developed on its own dedicated git
  feature branch — never committed directly to `main`. A branch MUST exist before `spec.md` is
  written, and that spec's plan, tasks, and implementation MUST land on the same branch until it
  is merged into `main`. This is enforced automatically by the installed "Git Branching Workflow"
  extension (`.specify/extensions/git`), whose mandatory `before_specify` hook creates the branch
  as part of running `/speckit-specify`. `main` MUST only ever contain the spec-kit framework
  itself (constitution, templates, scripts, extensions) plus merged, completed features.
- Each unit of work flows through the spec-kit pipeline: `/speckit-specify` →
  (optional `/speckit-clarify`) → `/speckit-plan` → (optional
  `/speckit-checklist`) → `/speckit-tasks` → (optional `/speckit-analyze`) →
  `/speckit-implement`.
- Every `/speckit-plan` run MUST include an explicit Constitution Check against
  the five principles above before design work proceeds; any violation MUST be
  justified in the plan's Complexity Tracking section or the simpler
  alternative MUST be used instead.
- Manual verification on a real device or emulator homescreen is required before
  considering a feature done — automated tests alone do not prove a widget
  renders and updates correctly.

## Governance

This constitution supersedes ad hoc practices for this project. Amendments are
made by editing this file directly, bumping the version per semantic versioning
(MAJOR: principle removed/redefined incompatibly; MINOR: principle or section
added or materially expanded; PATCH: wording/typo/clarification only), and
updating the Sync Impact Report at the top of this file. Since this is a
single-maintainer project, the author's edit to this file IS the approval —
no separate review process is required, but every amendment MUST still update
the version and dates below. All future specs and plans MUST be checked against
the current version of this document.

**Version**: 1.1.0 | **Ratified**: 2026-08-23 | **Last Amended**: 2026-08-23
