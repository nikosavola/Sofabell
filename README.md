# Sofabell

A gym interval timer for Android. Set how long a set lasts and how long to rest, press play, and the two take turns
until you stop. A sound of your choice ends each one, so you can leave the phone on the floor.

| Set | Setup | Rest | Over other apps | Notification | Sounds |
| --- | --- | --- | --- | --- | --- |
| ![](fastlane/metadata/android/en-US/images/phoneScreenshots/1.png) | ![](fastlane/metadata/android/en-US/images/phoneScreenshots/2.png) | ![](fastlane/metadata/android/en-US/images/phoneScreenshots/3.png) | ![](fastlane/metadata/android/en-US/images/phoneScreenshots/4.png) | ![](fastlane/metadata/android/en-US/images/phoneScreenshots/5.png) | ![](fastlane/metadata/android/en-US/images/phoneScreenshots/6.png) |

- Both times go from 5 seconds to 59:55, and are remembered with their sounds.
- The sound plays over your music, which gets quieter for a moment. The phone also vibrates.
- With the screen off or another app open, the timer goes on. The time left stays in the status bar, and a card
  with pause and skip pops up at every change.
- The first set starts after five seconds to get ready. The stopwatch button turns that off, and skip starts at once.
- The last three seconds before every set tick, while the colour of the set rises on the screen.
- Skip ends a set early. Pause waits for as long as you like, and is also the way to stop.
- On Android 16 and newer, assistants can start, pause, skip, stop and read the timer through
  [app functions](https://developer.android.com/ai/appfunctions). Android only lets a few assistants use them so far.

It needs Android 13 or newer. The countdown in the status bar and the app functions need Android 16. For Android 11 and
12, build a separate APK with `just build variant=android-11`.

## Watch

`wear` is a version for Wear OS 3 and newer. It has the same timer with a screen for a round watch, vibrates at the end
of each set and rest, and works without a phone. It is new and has only run on an emulator so far. Put it on a watch with
`just install-wear SERIAL`.

| Set | Setup | Rest | Time |
| --- | --- | --- | --- |
| ![](design/wear-screenshots/1.png) | ![](design/wear-screenshots/2.png) | ![](design/wear-screenshots/3.png) | ![](design/wear-screenshots/4.png) |

## Development

Run `just` to see all recipes. `just verify` does the same as CI, and `just install SERIAL` puts the release build on a
phone. It is signed with the debug key unless there is a `keystore.properties` with the release key.

`just sweep` draws every screen at several window and text sizes, checks it for cut text, small targets and missing
labels, and carries out the common tasks while counting taps. The frames are in `app/build/screen-sweep`,
`app/build/journeys` and `wear/build/screen-sweep`.

`just a11y SERIAL` runs the checks of Google's Accessibility Scanner on every screen of a device, and calls the app
functions.

- [Releasing](docs/RELEASING.md): the release key, versions and tags
- [Play Store submission](docs/PLAY_STORE.md): the listing, permissions and forms
- [F-Droid submission](docs/F-DROID.md): the recipe and its checks
- [Privacy policy](https://nikosavola.github.io/Sofabell/privacy.html): `Sofabell/privacy.html` in the
  [nikosavola.github.io](https://github.com/nikosavola/nikosavola.github.io) repository

## Licence

[Apache 2.0](LICENSE). The sounds are synthesized by `tools/make_cues.py`, run with `just cues`, and have the same
licence. The icons are [Material Symbols](https://fonts.google.com/icons) by Google, also under Apache 2.0.
