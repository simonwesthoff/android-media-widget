# Implementation Plan: Rich Media Controls

**Branch**: `002-rich-media-controls` | **Date**: 2026-09-01 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/002-rich-media-controls/spec.md`

## Summary

Extends the existing 4x1 widget (specs/001-media-session-widget) with cover art, title, artist, and
skip-to-previous/skip-to-next controls, without changing its grid footprint or any of its existing
states. All new data (metadata, skip availability) is read from the same `MediaController` the
widget already holds for the active session — no new permission, no new dependency, and critically,
no network access: cover art is read only from the session's locally-embedded artwork, never fetched
from a URI, per the constitution's Minimal Permissions & Privacy principle. The layout is fixed by
the spec: cover art as a left-side square; the right side split into title/artist (top) and
prev/play-pause/next controls (bottom).

## Technical Context

**Language/Version**: Kotlin (unchanged from specs/001-media-session-widget — same AGP 9.3.1 /
Kotlin 2.2.10 project).

**Primary Dependencies**: None added. `androidx.glance:glance-appwidget` (already a dependency)
already provides everything needed: `Image`/`ImageProvider` (both drawable-resource and `Bitmap`
variants) and `ColorFilter.tint()` for theme-aware icon coloring — verified against the actual
1.1.1 jar rather than assumed, given the project's prior experience with guessing Glance API
locations wrong.

**Storage**: N/A — unchanged. Cover art, title, artist, and skip availability are all re-read live
from the active `MediaController` on every render; nothing is cached to disk or persisted across
process restarts.

**Testing**: Same philosophy as specs/001-media-session-widget: the pure logic
(`WidgetStateMapping`'s pass-through of the new fields) gets unit tests; the new
Android-framework-dependent extraction (reading `MediaMetadata`, downscaling a `Bitmap`, reading
the `PlaybackState` actions bitmask) is thin platform-API usage verified manually on-device, not
automated — consistent with the existing test scope, not expanding it. `ActiveSessionSelector`
itself needs no new tests since its selection logic (based on `isPlaying`/`lastPositionUpdateTime`)
is untouched by this feature.

**Target Platform**: Unchanged — `minSdk` 34, `compileSdk`/`targetSdk` 37, the same Pixel 6 test
device.

**Performance Goals**: Downscaled cover art must stay well under the binder transaction size Glance
pushes through `RemoteViews` (historically ~1MB shared across everything in one transaction) —
addressed by downscaling to a small fixed pixel size before it ever reaches Glance, regardless of
the source image's actual resolution (some apps embed multi-megapixel artwork).

**Constraints**: No network calls, full stop — cover art comes only from `MediaMetadata`'s
embedded-bitmap keys (`METADATA_KEY_ALBUM_ART` / `METADATA_KEY_ART`), never from
`METADATA_KEY_ALBUM_ART_URI` / `METADATA_KEY_ART_URI`, which would require the widget to fetch a
URI itself. This is a hard constitution requirement (III. Minimal Permissions & Privacy), not just
a preference.

**Project Type**: Mobile app — same single Gradle module (`app/`), no structural change.

**Scale/Scope**: Same single-user/single-device scope. Widget stays 4x1 (spec FR-010) — one fixed
layout, no responsive/multi-size variants, no configuration options.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Check | Result |
|---|---|---|
| I. Widget-Only Scope | All new content renders inside the existing single widget; `MainActivity` is untouched; no new screens. | PASS |
| II. System MediaSession Integration | Title/artist/art come from `MediaMetadata`; skip availability from `PlaybackState.getActions()` — both standard, app-agnostic `MediaController` APIs already in use. | PASS |
| III. Minimal Permissions & Privacy | No new permission requested. Cover art is read exclusively from locally-embedded `MediaMetadata` bitmap fields — no network call, no URI fetch, honoring the constitution's explicit ban on network access without a spec that approves the trade-off (this spec does not approve one). | PASS |
| IV. Simplicity & YAGNI | No new dependency, no new module, no configuration/responsive-layout system — one fixed 4x1 layout as the spec explicitly requires, even though it's tight. | PASS |
| V. Reliable, Low-Overhead Updates | Reuses the existing event-driven `MediaController.Callback` mechanism; adds `onMetadataChanged` (see research.md #4) to the same callback object — still zero polling. | PASS |
| Feature Branch Workflow | Developed on `002-rich-media-controls`, created via the git extension's `before_specify` hook, per the constitution. | PASS |

No violations — Complexity Tracking table is not needed.

**Post-Phase 1 re-check**: `data-model.md` and `contracts/` add fields and two new action types but
no new component, dependency, permission, or persistence beyond what Technical Context already
declares. All six rows above still PASS unchanged.

## Project Structure

### Documentation (this feature)

```text
specs/002-rich-media-controls/
├── plan.md              # This file
├── research.md           # Phase 0 output
├── data-model.md          # Phase 1 output
├── quickstart.md          # Phase 1 output
├── contracts/             # Phase 1 output (updates existing 001 contract docs' structure, new content)
│   ├── widget-actions.md
│   └── system-integration.md
└── tasks.md               # Phase 2 output (/speckit-tasks — not created by this command)
```

### Source Code (repository root)

No new source directories — this feature modifies existing files and adds a small number of new
ones inside the existing structure from specs/001-media-session-widget:

```text
app/src/main/java/de/simonwesthoff/mediawidget/
├── media/
│   ├── ActiveMediaSession.kt          # MODIFIED: + title, artist, coverArt, canSkipToPrevious, canSkipToNext
│   └── MediaSessionListenerService.kt # MODIFIED: + onMetadataChanged override; extraction extended
├── widget/
│   ├── WidgetDisplayState.kt          # MODIFIED: PlaybackControl carries the new fields
│   ├── WidgetStateMapping.kt          # MODIFIED: passes new fields through unchanged
│   ├── MediaWidget.kt                 # MODIFIED: new layout for the PlaybackControl branch only
│   ├── TogglePlaybackAction.kt        # UNCHANGED
│   ├── SkipToPreviousAction.kt        # NEW: mirrors TogglePlaybackAction's shape
│   └── SkipToNextAction.kt            # NEW: mirrors TogglePlaybackAction's shape
└── (ActiveSessionSelector.kt, MainActivity.kt, NotificationAccess.kt — all UNCHANGED)

app/src/main/res/
├── drawable/                          # NEW: ic_default_album_art, ic_skip_previous, ic_play, ic_pause, ic_skip_next
└── values/strings.xml                 # MODIFIED: + unknown-title/artist text, content descriptions

app/src/test/java/de/simonwesthoff/mediawidget/
└── widget/WidgetStateMappingTest.kt   # MODIFIED: assertions extended for the new fields
    (media/ActiveSessionSelectorTest.kt — UNCHANGED, selection logic untouched)
```

**Structure Decision**: No structural change to the single-module layout established in
specs/001-media-session-widget. Two new small `ActionCallback` classes follow the exact shape of
the existing `TogglePlaybackAction` rather than introducing a generic/parameterized "skip action"
abstraction — three near-identical small classes are simpler and more consistent with the existing
codebase than adding `ActionParameters` plumbing not used anywhere else in the project (Simplicity
& YAGNI).

## Complexity Tracking

*No entries — Constitution Check reported no violations.*
