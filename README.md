# android-media-widget
A widget that can be put on Android launchers to control the Android media session of any app that is currently playing.

Built with [spec-kit](https://github.com/github/spec-kit) — see `specs/001-media-session-widget/` for the spec, plan, and tasks behind this MVP.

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
3. Play something in any media app. The widget shows a play/pause control for whatever is
   currently playing and toggles it on tap. If nothing is playing, it shows "no media session".
   If access hasn't been granted yet, it shows "grant permissions to see media" — tapping it opens
   the same settings screen directly, without needing to open the app.

## Tests

```sh
./gradlew test
```

Runs the unit tests for the two pure-logic units: which session the widget picks when several are
active (`ActiveSessionSelectorTest`), and what the widget renders for a given permission/session
state (`WidgetStateMappingTest`). Widget rendering and system-permission behavior are verified
manually on-device — see `specs/001-media-session-widget/quickstart.md`.
