# Sofabell

A gym interval timer for Android. Set how long a set lasts and how long to rest, press play, and the two take turns
until you stop. A sound of your choice ends each one, so you can leave the phone on the floor.

| Set | Setup | Rest | Over other apps | Notification | Sounds |
| --- | --- | --- | --- | --- | --- |
| ![](src/phone/fastlane/metadata/android/en-US/images/phoneScreenshots/1.png) | ![](src/phone/fastlane/metadata/android/en-US/images/phoneScreenshots/2.png) | ![](src/phone/fastlane/metadata/android/en-US/images/phoneScreenshots/3.png) | ![](src/phone/fastlane/metadata/android/en-US/images/phoneScreenshots/4.png) | ![](src/phone/fastlane/metadata/android/en-US/images/phoneScreenshots/5.png) | ![](src/phone/fastlane/metadata/android/en-US/images/phoneScreenshots/6.png) |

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

`wear` is a version for Wear OS 3 and newer, with the same timer on a round screen. It works without a phone. Put it
on a watch with `just install-wear SERIAL`.

- The set and the rest each end with a vibration of their own. There are six to choose from, drawn as their rhythm, and
  each can be felt when picked. Vibration and sound can also be turned off.
- The colour of the new timer fills the screen for a moment at every change.
- It has the same app functions as the phone app. No assistant on a watch is known to use them yet.
- A tile next to the watch face starts the timer with one tap, and then shows and controls it.
- The timer stays one tap away on the watch face, and the time goes on counting while the screen is dimmed. A switch at
  the end of the vibrations leaves only the minutes there, to save the battery.

| Set | Setup | Rest | Get ready | Vibration | Tile | Tile with the timer |
| --- | --- | --- | --- | --- | --- | --- |
| ![](src/watch/fastlane/metadata/android/en-US/images/wearScreenshots/1.png) | ![](src/watch/fastlane/metadata/android/en-US/images/wearScreenshots/2.png) | ![](src/watch/fastlane/metadata/android/en-US/images/wearScreenshots/3.png) | ![](src/watch/fastlane/metadata/android/en-US/images/wearScreenshots/4.png) | ![](src/watch/fastlane/metadata/android/en-US/images/wearScreenshots/5.png) | ![](src/watch/fastlane/metadata/android/en-US/images/wearScreenshots/6.png) | ![](src/watch/fastlane/metadata/android/en-US/images/wearScreenshots/7.png) |

## TV

`tv` is a version for Android TV and Google TV with Android 11 or newer, with digits to read from across the room. The
remote does everything, and leaving the app pauses the timer. Put it on a TV with `just install-tv SERIAL`.

| Set | Setup | Rest | Changing a time | Paused |
| --- | --- | --- | --- | --- |
| ![](src/tv/fastlane/metadata/android/en-US/images/tvScreenshots/1.png) | ![](src/tv/fastlane/metadata/android/en-US/images/tvScreenshots/2.png) | ![](src/tv/fastlane/metadata/android/en-US/images/tvScreenshots/3.png) | ![](src/tv/fastlane/metadata/android/en-US/images/tvScreenshots/4.png) | ![](src/tv/fastlane/metadata/android/en-US/images/tvScreenshots/5.png) |

## Android Auto

The builds from GitHub and F-Droid are made to open on the screen of a parked car too, with a phone on Android 15 or
newer. The timer pauses when the car starts to move and Android Auto closes the app. This hasn't been tried in a car yet.
Android Auto may still hide the app, because games are the only apps for parked cars that it officially shows.

The version on Google Play leaves this out. Google only accepts
[a few kinds of apps](https://developer.android.com/training/cars#supported-app-categories) in cars, such as
navigation, media and games, and a timer is none of them.

Android Auto hides apps from other sources until you allow them:

1. Open the settings of Android Auto on the phone, and tap the version at the bottom until it lists the permissions.
2. Tap that list ten times and accept the developer mode.
3. Open the developer settings from the menu in the corner, and turn on unknown sources.

## Development

Run `just` to see all recipes. `just verify` runs the checks of CI except for the F-Droid recipe, and `just install SERIAL` puts the release build on a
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
