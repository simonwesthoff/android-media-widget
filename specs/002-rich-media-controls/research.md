# Phase 0 Research: Rich Media Controls

No `NEEDS CLARIFICATION` markers remained in the Technical Context — the layout/size question was
resolved directly by the user in spec.md FR-010/FR-011. This document records the concrete
implementation decisions for the new content.

## 1. Cover art source: embedded bitmap only, never a URI

- **Decision**: Read cover art from `MediaMetadata.METADATA_KEY_ALBUM_ART`, falling back to
  `METADATA_KEY_ART`, both of which return a `Bitmap` embedded directly in the metadata `Bundle`.
  `METADATA_KEY_ALBUM_ART_URI` / `METADATA_KEY_ART_URI` are never read or resolved.
- **Rationale**: The constitution (III. Minimal Permissions & Privacy) bans network calls unless a
  spec explicitly approves the trade-off — this spec doesn't. Resolving an arbitrary URI would, in
  the general case, mean either a network fetch (for a remote URL) or a cross-app `content://`
  read requiring a granted URI permission we have no guarantee of holding. The embedded-bitmap
  fields require neither: they arrive as part of the same `MediaMetadata` object we already read
  via the notification-listener-gated `MediaController`, with no extra I/O or permission. Most
  modern media apps embed the bitmap directly precisely so lock-screen/Android Auto/widget
  consumers like this one can use it without extra work.
- **Alternatives considered**: Fetching `METADATA_KEY_ALBUM_ART_URI` via `ContentResolver` or
  `HttpURLConnection` — rejected outright as a constitution violation for this spec.

## 2. Title/artist extraction and fallback chain

- **Decision**: Title = `getString(METADATA_KEY_DISPLAY_TITLE)`, falling back to
  `getString(METADATA_KEY_TITLE)`. Artist = `getString(METADATA_KEY_ARTIST)`, falling back to
  `getString(METADATA_KEY_ALBUM_ARTIST)`. Any blank string (`isNullOrBlank()`) at any step is
  treated as absent, not just a literal `null` — normalized to Kotlin `null` at extraction time,
  before the value ever reaches `ActiveMediaSession`.
- **Rationale**: `DISPLAY_TITLE` is the field Android's own media notification style and Android
  Auto prefer when present, since apps sometimes format it differently from the raw `TITLE` (e.g.
  live-stream apps put the current show name in `DISPLAY_TITLE`). Falling back to `ALBUM_ARTIST`
  for artist mirrors standard media-player behavior when a track's specific artist isn't set.
  Normalizing blank-to-null at extraction time means every downstream consumer (the pure
  `WidgetStateMapping` layer, the rendering layer) can use a single `== null` check for "show the
  fallback text" per spec.md's edge case ("empty string treated the same as absent").
- **Alternatives considered**: Only reading `METADATA_KEY_TITLE`/`METADATA_KEY_ARTIST` — simpler,
  but would show blank/wrong info for the (common) apps that only populate `DISPLAY_TITLE` or
  `ALBUM_ARTIST`.

## 3. Skip availability: already delivered by the existing callback

- **Decision**: `canSkipToPrevious` = `(playbackState.actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L`;
  `canSkipToNext` analogous with `ACTION_SKIP_TO_NEXT`. Read from the same `PlaybackState` object
  already obtained in `toActiveMediaSessionOrNull()` for `isPlaying`.
- **Rationale**: The actions bitmask is part of `PlaybackState`, and `MediaController.Callback
  .onPlaybackStateChanged` — already implemented — fires whenever `PlaybackState` changes,
  including when only its actions bitmask changes (e.g., reaching the end of a queue disables
  "next"). No new callback is needed for this specific piece of data.
- **Alternatives considered**: None — this is a direct, already-covered read.

## 4. Metadata changes need a *new* callback override

- **Decision**: `MediaSessionListenerService`'s existing `MediaController.Callback` object must
  additionally override `onMetadataChanged(metadata: MediaMetadata?)`, calling the same
  `requestRender()`/`pushUpdate()` path the existing `onPlaybackStateChanged` does.
- **Rationale**: This is the one genuinely easy-to-miss piece of this feature. Track metadata
  (title/artist/art) is delivered via `onMetadataChanged`, a *separate* callback from
  `onPlaybackStateChanged`. A session that advances to a new track within an unbroken play state
  (still `STATE_PLAYING` throughout, e.g. gapless queue playback) fires `onMetadataChanged` without
  necessarily firing `onPlaybackStateChanged` at all — without this override, the widget would keep
  showing the *previous* track's cover art/title/artist indefinitely after a real track change,
  even though play/pause and skip-availability would stay correctly up to date. Both callbacks must
  trigger the same recompute-and-render path.
- **Alternatives considered**: Polling metadata alongside the existing playback-state callback —
  rejected; unnecessary given the callback already exists and fires reliably, and would violate the
  no-polling requirement (V. Reliable, Low-Overhead Updates) for no benefit.

## 5. Downscaling cover art before it reaches Glance

- **Decision**: Before storing a non-null album art `Bitmap` in `ActiveMediaSession`, downscale it
  to a small fixed size (128×128px) via `ThumbnailUtils.extractThumbnail`, preserving a square
  center-crop. If extraction/downscaling throws for any reason, treat it the same as no art being
  present (falls back to the default placeholder) rather than propagating an exception.
- **Rationale**: `RemoteViews` (what Glance compiles down to) parcels bitmaps as part of a Binder
  transaction with a shared size ceiling across the whole transaction (historically ~1MB total,
  `TransactionTooLargeException` beyond it). Some apps embed multi-megapixel original artwork in
  `MediaMetadata` — passing that directly could intermittently crash the widget update depending on
  what else is in the transaction. 128×128px is comfortably larger than the on-screen square (a
  single 4x1 row is roughly 60-70dp tall in practice per on-device measurement during
  specs/001-media-session-widget's testing) even accounting for higher-density screens, while
  keeping the bitmap payload trivially small (a few KB, not megabytes).
- **Alternatives considered**: Passing the original bitmap through unmodified — rejected as a
  latent crash risk that would only surface with certain apps/artwork sizes, exactly the kind of
  bug that's easy to miss in casual testing and only bites later. Caching a scaled copy to disk —
  rejected; unnecessary given re-extraction on every render is already the project's established
  pattern (specs/001-media-session-widget Storage decision) and this is cheap.

## 6. New visual assets

- **Decision**: Add five small vector drawables: a generic default album-art placeholder
  (`ic_default_album_art`), and four transport icons (`ic_skip_previous`, `ic_play`, `ic_pause`,
  `ic_skip_next`) — replacing the previous plain-text "Play"/"Pause" labels with icon buttons to
  fit three controls into the bottom half of a single 4x1 row, per spec.md FR-011.
- **Rationale**: Standard vector drawables are simple, tiny, resolution-independent, and need no
  new dependency. Text labels for three side-by-side controls ("Prev" / "Pause" / "Next") would be
  both less recognizable and harder to fit than icons in the available width.
- **Alternatives considered**: Keeping text labels — rejected as impractical for three controls in
  the tight bottom half of a single row; the spec itself (Edge Cases) requires each control stay
  individually distinguishable and tappable, which icons serve better here than compressed text.

## 7. Disabled skip controls: no "enabled" API, so behavior + appearance are two separate decisions

- **Decision**: When a direction is unavailable, the corresponding control's Glance composable
  simply does not get a `clickable(...)` modifier attached at all (so a tap does nothing — no
  `ActionCallback` is even wired up), and its icon is tinted with a visually muted color
  (`GlanceTheme.colors.onSurfaceVariant`, a lower-emphasis theme role than the enabled state's
  `GlanceTheme.colors.onBackground`) via `ColorFilter.tint(...)`. Both aspects are driven by the
  same `canSkipToPrevious`/`canSkipToNext` boolean, so they can't drift out of sync with each
  other.
- **Rationale**: Glance's `Image`/click-modifier API has no built-in "disabled button" concept
  (unlike a full View-based `Button`), so both the functional (FR-007: "non-functional when not
  available") and visual (FR-007: "shown... disabled (visibly)") requirements have to be
  implemented explicitly, from the same boolean, rather than relying on one API call to give both
  for free.
- **Alternatives considered**: Hiding the control entirely when unavailable — explicitly rejected
  by spec.md's Edge Cases ("both controls MUST be shown, both disabled — not hidden").

## 8. Icon tinting stays theme-aware

- **Decision**: Enabled icons use `ColorFilter.tint(GlanceTheme.colors.onBackground)` — the same
  color role already used for the widget's text (see specs/001-media-session-widget's theme fix).
  Disabled icons use `ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant)`.
- **Rationale**: Keeps the icons correctly readable across light/dark/dynamic system themes for the
  same reason text needed this fix — a hardcoded icon tint would risk the identical
  low-contrast/wrong-scheme problem already found and fixed once in this project.
- **Alternatives considered**: A single fixed icon color regardless of theme — rejected as a
  regression of the theme-awareness fix already made in specs/001-media-session-widget.
