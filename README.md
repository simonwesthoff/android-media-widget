# android-media-widget
A widget that can be put on Android launchers to control the Android media session of any app that is currently playing.

Built with [spec-kit](https://github.com/github/spec-kit) — see `specs/001-media-session-widget/` for the spec, plan, and tasks behind the original MVP, and `specs/002-rich-media-controls/` for the cover art / title / artist / skip controls that extend it.

## Build & install

Requires Android Studio (or its bundled JDK) and an Android 14+ device/emulator (`minSdk` 34).

```sh
./gradlew installDebug
```

Or open the project in Android Studio and run the `app` configuration.

## First run

1. Launch the app once — it will tell you notification access isn't granted yet and offer a
   "Grant access" button that opens the exact system settings screen for it. Enable the app there.
2. From the home screen, long-press an empty area → Widgets → **Media Widget**, and place the 4x1
   widget.
3. Play something in any media app. The widget shows that session's cover art, title, and artist
   on the left/top, and previous/play-pause/next controls along the bottom — tap any of them to
   control playback directly from the home screen. Missing metadata falls back to "Unknown Title"
   / "Unknown Artist" / a default cover art icon, and a skip control is shown disabled (dimmed)
   whenever the active session doesn't currently support that direction. If nothing is playing, the
   widget shows "no media session". If access hasn't been granted yet, it shows
   "grant permissions to see media" — tapping it opens the same settings screen directly, without
   needing to open the app.

## Tests

```sh
./gradlew test
```

Runs the unit tests for the two pure-logic units: which session the widget picks when several are
active (`ActiveSessionSelectorTest`), and what the widget renders for a given permission/session
state, including cover art/title/artist/skip pass-through (`WidgetStateMappingTest`). Widget
rendering and system-permission behavior are verified manually on-device — see
`specs/001-media-session-widget/quickstart.md` and `specs/002-rich-media-controls/quickstart.md`.
