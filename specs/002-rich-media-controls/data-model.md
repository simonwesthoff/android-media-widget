# Phase 1 Data Model: Rich Media Controls

This extends specs/001-media-session-widget/data-model.md — read that first. No entity is
replaced; `ActiveMediaSession` and `WidgetDisplayState.PlaybackControl` gain fields, and the
Selection Rule / Mapping rule are otherwise unchanged. As before, nothing here is persisted (see
research.md #5 — re-extracted live on every render, never cached to disk).

## ActiveMediaSession (extended)

| Field | Type | Notes |
|---|---|---|
| `ownerPackageName` | String | Unchanged from 001. |
| `isPlaying` | Boolean | Unchanged from 001. |
| `lastPositionUpdateTime` | Long | Unchanged from 001. Still the *only* field the Selection Rule uses — new fields below play no part in which session gets chosen. |
| `title` | String? | **New.** From `MediaMetadata`, `DISPLAY_TITLE` → `TITLE` fallback chain (research.md #2). `null` means genuinely absent *or* blank — normalized at extraction. |
| `artist` | String? | **New.** `ARTIST` → `ALBUM_ARTIST` fallback chain. Same null/blank normalization as `title`. |
| `coverArt` | Bitmap? | **New.** From `MediaMetadata`, `ALBUM_ART` → `ART` fallback chain (research.md #1), already downscaled to 128×128px by extraction time (research.md #5). `null` means no embedded art was available, or downscaling failed. |
| `canSkipToPrevious` | Boolean | **New.** From `PlaybackState.actions` (research.md #3). |
| `canSkipToNext` | Boolean | **New.** From `PlaybackState.actions`. |

All five new fields are non-optional constructor parameters (no defaults) — every call site must
be explicit about them, so a future change can't silently forget to populate one.

**Selection Rule**: unchanged from specs/001-media-session-widget — still based solely on
`isPlaying` and `lastPositionUpdateTime`. The new fields ride along on whichever `ActiveMediaSession`
the existing rule picks; they have no bearing on the pick itself (spec.md FR-008).

## WidgetDisplayState.PlaybackControl (extended)

| Field | Type | Notes |
|---|---|---|
| `isPlaying` | Boolean | Unchanged from 001. |
| `title` | String? | **New.** Carried through as-is from `ActiveMediaSession.title` — fallback-text resolution ("Unknown Title") happens at render time (see below), not here, consistent with how `PermissionNeeded`/`NoMedia`'s display text is already resolved via `context.getString(...)` in the rendering layer rather than baked into the state type. |
| `artist` | String? | **New.** Same treatment as `title`. |
| `coverArt` | Bitmap? | **New.** Carried through as-is; fallback-image resolution happens at render time. |
| `canSkipToPrevious` | Boolean | **New.** Carried through as-is. |
| `canSkipToNext` | Boolean | **New.** Carried through as-is. |

**Mapping rule**: unchanged shape from 001 — `PermissionNeeded`/`NoMedia` remain empty data
objects with no payload (spec.md FR-009); only the `PlaybackControl` branch carries the new fields,
copied straight from the selected `ActiveMediaSession` with no transformation:

```text
mapState(permission, session) =
  if !permission.isGranted -> PermissionNeeded
  else if session == null  -> NoMedia
  else -> PlaybackControl(
            isPlaying = session.isPlaying,
            title = session.title,
            artist = session.artist,
            coverArt = session.coverArt,
            canSkipToPrevious = session.canSkipToPrevious,
            canSkipToNext = session.canSkipToNext,
          )
```

## Rendering-time fallback resolution (new, in the widget composable — not a data type)

Two small pure functions, analogous to the existing `WidgetDisplayState.label(context)`:

| Input | Output |
|---|---|
| `title == null` | `context.getString(R.string.widget_unknown_title)` ("Unknown Title") |
| `title != null` | `title` itself |
| `artist == null` | `context.getString(R.string.widget_unknown_artist)` ("Unknown Artist") |
| `artist != null` | `artist` itself |
| `coverArt == null` | `ImageProvider(R.drawable.ic_default_album_art)` |
| `coverArt != null` | `ImageProvider(coverArt)` |

## Relationships

```text
PermissionState ─┐
                  ├─▶ WidgetStateMapping ─▶ WidgetDisplayState ─▶ (rendered by MediaWidget,
ActiveMediaSession* ┘        ▲                                     fallback text/image resolved here)
       ▲                     │
       │              ActiveSessionSelector (unchanged: isPlaying + lastPositionUpdateTime only)
       │                     │
  MediaController[] ◀── MediaSessionManager.getActiveSessions()
       ▲                     ▲
MediaSessionListenerService (adds onMetadataChanged alongside the existing onPlaybackStateChanged;
                              extraction extended to read MediaMetadata + PlaybackState.actions
                              and downscale any embedded Bitmap before it reaches ActiveMediaSession)
```

No new lifecycle, no state transitions beyond the existing "recomputed on the next relevant system
event" model — `onMetadataChanged` is simply a second event source feeding the same recompute path.
