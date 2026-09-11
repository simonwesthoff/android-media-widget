# Contract: New Android System API Usage

Extends specs/001-media-session-widget/contracts/system-integration.md — all contracts there
(permission check/deep-link, `NotificationListenerService`, active session enumeration, per-session
state changes, playback control, widget push update) are unchanged and still apply. This document
covers only the additional system surfaces this feature depends on.

## Track metadata read

- **Call**: `mediaController.metadata` → `MediaMetadata?`
- **Fields read**: `METADATA_KEY_DISPLAY_TITLE`, `METADATA_KEY_TITLE`, `METADATA_KEY_ARTIST`,
  `METADATA_KEY_ALBUM_ARTIST`, `METADATA_KEY_ALBUM_ART`, `METADATA_KEY_ART` — see research.md #1
  and #2 for the exact fallback order. **Never read**: `METADATA_KEY_ALBUM_ART_URI` /
  `METADATA_KEY_ART_URI` (research.md #1 — would require network/cross-app I/O this project's
  constitution forbids).
- **Contract**: `metadata` may be `null` (no metadata set yet) or any individual field may be
  absent/blank — all are treated as "not provided" per spec.md's fallback requirements, normalized
  at extraction time (research.md #2).

## Metadata change notification (new callback override)

- **Call**: `mediaController.registerCallback(MediaController.Callback)`, now additionally
  overriding `onMetadataChanged(metadata: MediaMetadata?)` on the same callback object already
  registered per specs/001-media-session-widget's contract (`onPlaybackStateChanged`,
  `onSessionDestroyed`).
- **Contract**: Fires whenever the active session's metadata changes — including a new track
  starting without any accompanying playback-state transition (research.md #4). Must trigger the
  same recompute-and-push-update path as the existing callbacks; must not be forgotten, since its
  absence produces a widget that plays/pauses/skips correctly but silently shows stale track info.

## Skip-availability read

- **Call**: `mediaController.playbackState?.actions` → `Long` (bitmask)
- **Contract**: `(actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L` and
  `(actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L` determine `canSkipToPrevious` /
  `canSkipToNext` respectively. Already delivered by the existing `onPlaybackStateChanged`
  callback — no new registration needed for this piece (research.md #3).

## Skip commands

- **Call**: `mediaController.transportControls.skipToPrevious()` / `.skipToNext()`
- **Contract**: Same best-effort semantics as the existing `play()`/`pause()` contract — no
  synchronous confirmation; success observed indirectly via the next metadata/playback-state
  callback.

## Bitmap downscaling (local computation, not a system API call per se)

- **Call**: `android.media.ThumbnailUtils.extractThumbnail(bitmap, 128, 128)`
- **Contract**: Purely local/synchronous; no I/O, no permission. Must be wrapped defensively — if
  it throws for any reason (e.g., a corrupt/degenerate source bitmap), the result is treated as "no
  cover art" (falls back to the default placeholder), not propagated as a crash (research.md #5).
