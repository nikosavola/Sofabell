# AGENTS.md

`README.md` says what the app does, and `just` lists the commands.

## Layout

`core` has what the apps share, `app` is the phone app, `wear` the watch app and `tv` the one for Android TV. In `core`:

- `timer/Session.kt` works out the phase and the time left from one start time. Nothing counts ticks, so nothing drifts.
- `timer/GymTimer.kt` holds the running session for the whole process. The screen, the service and the notification
  buttons all go through it.
- `timer/SessionService.kt` follows the session in both apps, and plays the sounds and vibrations. The service of each app
  extends it and only looks after its notification.
- `cue/` has the sounds and vibrations and `PlanStore.kt` the saved settings.
- `assistant/TimerFunctions.kt` has the app functions, which let an assistant run the timer.

In `app`:

- `timer/TimerService.kt` updates the notification.
- `timer/TimerNotifications.kt` has the two looks of the notification. `TimerCard.kt` is the one that pops up.
- `ui/` has the two screens. The `ui` module has what they share with other big screens: `RunScreen.kt`, which gets its
  buttons from the app, and `SofabellTheme.kt`.

`src/phone` of `app` has `CarActivity.kt`, which opens the same screens in a parked car with Android Auto. It has only
run on a second screen of an emulator. It is a plain activity, because Android Auto never shows apps made with the Car
App Library unless they come from a store it trusts.

In `tv`, `MainActivity.kt` plays the sounds itself and `ui/` has the screens. There is no service, because Google wants
media controls for sounds that go on after leaving a TV app. So leaving pauses the timer.

In `wear`, `OngoingTimer.kt` puts the timer on the watch face, `tile/` has the tile and `ui/` the screens. The apps
never talk to each other. The library for that is Google's and not free software.

## Rules

- Android 17 mutes background sounds unless a foreground service was started with the app on screen. Call
  `startForeground` only from `onStartCommand`, and change the notification with `notify`. Starting it again from the
  background takes the right to play sounds away.
- An assistant can start the timer with the app closed. That one is muted on Android 17 until the app has been opened,
  which is why `MainActivity.onResume` starts the service again. No app function may start the service while a session
  exists.
- The KDoc in `TimerFunctions.kt` and `res/xml/app_metadata.xml` are what an assistant reads, so they describe behaviour
  and limits to a caller. Omitted parameters arrive as null, whatever default the code declares.
- Logic that both apps need goes into `core`. `app` and `wear` hold screens and notifications.
- No text on the screens, except for the privacy policy on the watch and the TV, which Google Play wants to see in the app. Use
  icons and digits. Every control still needs a content description.
- Android drops the countdown in the status bar for a notification with its own layout or a coloured background. So the
  card is only up for a few seconds, and a plain Live Update takes its place.
- On Android 17 the Live Update has the times in large digits, which the system counts down by itself. It has no
  chronometer, because the header would show the same time again. Older versions get the bar, which only moves with a new
  notification.
- While the app is open the notification is on a channel of low importance. A Samsung phone with brief pop-ups showed it
  over the app although it was silent. Outside the app it stays on the timer channel, also when it isn't popping up,
  because Android can leave silent channels off the lock screen.
- A button in the notification must not move or remove what is under the finger. A silent update removes a card that has
  popped up.
- The time to get ready is the rest of set 0, so pause, skip and the sound at its end work as in any rest. What the
  screen and the notification show for it is in `ui/MomentLook.kt`.
- Orange is the set and blue is the rest, everywhere. The icon and the shape of the ring say the same without colour.
- The wheels move in steps of 5 seconds and keep their momentum. Material's `ScrollField` does not.
- Stop shows only while paused, in the app and in the notification, so that a stray tap can't lose the set count.
- `TimerApp` loads the sounds at startup. `SoundPool` plays nothing for a sound that is still loading, and only logs
  `not READY`.
- A change to a screen needs a look at the frames from `just sweep`. The tap budgets in `JourneyTest` only go up on
  purpose.
- `just build variant=android-11` makes the APK for older phones, and the stores get the default. Guard newer APIs with
  `SDK_INT`. Lint only finds a missing guard in the `android-11` variant, which `just verify` and CI also check.

- Keep `versionCode` and `versionName` literal in `app/build.gradle.kts`, because F-Droid reads them as text. A version
  also changes the recipe in `metadata/` and needs a changelog in each listing. `tools/check_versions.py` compares them.
- A new permission or data leaving the phone changes `docs/PLAY_STORE.md`, the store description and the privacy policy,
  which is `Sofabell/privacy.html` in the nikosavola.github.io repository, next to `terms.html`.
- The watch app has the version name of the phone app, and its version code plus 1000.
- The watch app has two flavors. `play` has the id of the phone app, as Google wants, and `watch` has an id of its own
  for GitHub and F-Droid. Don't write either id into code or the manifest.
- F-Droid reads a `fastlane/` folder in the root for every app of the repository. So the listings are in `src/phone`,
  `src/watch` and `src/tv`, named after the flavors in the recipes.
- The phone app has two flavors with the same id. `play` is the bundle for Google Play, and `phone` is for GitHub and
  F-Droid. What Google Play refuses goes into `src/phone` of the module.
- The TV app has the version name of the phone app, its version code plus 2000, and the two flavors `play` and `tv`.
- Everything in the TV app works with the arrows and OK of a remote. What has the focus swaps its colours, and starts with
  the button that is needed most.
- Keep the watch app black. While the screen is dimmed it has thin outlines, nothing to press and one frame a second.
  Google advises against seconds there because they can go stale, but Niko wants them. The wake lock of the service keeps
  them right.
- The tile gets the whole session as formulas in `tile/LiveSession.kt`, which the watch works out every second. So nothing
  has to update it when a set or a rest ends. It starts the timer through `MainActivity`, because a tile may not start
  the service.
- Leave the progress ring of the Wear library alone. It animates to each new value, so a value that changes every frame
  never moves it.
- Dependencies are free software from Google's Maven repository and Maven Central, and build plugins may also come from
  the Gradle Plugin Portal. F-Droid takes nothing else.

## Checks on a device

The JVM tests cover what the notifications say and when they change, but not how they look, the sounds or the screen
being off. For background sound, run
`adb shell cmd audio set-enable-hardening throw`, start the timer, leave the app, and look for the app's `CONTROL_AUDIO`
entry in `adb shell cmd appops get fi.nikosavola.sofabell`. A `rejectTime` there means the sound was muted.

`TimerFunctionsCallTest` calls the app functions through Android, from version 16 on. adb can only reach them on
Android 17. List them with
`adb shell cmd app_function list-app-functions --package fi.nikosavola.sofabell`, and call one with:

```sh
adb shell "cmd app_function execute-app-function --package fi.nikosavola.sofabell --brief-yaml \
    --function 'fi.nikosavola.sofabell.assistant.TimerFunctions#startTimer' --parameters '{\"setSeconds\":30}'"
```

`--pending-intent-path property/androidAppfunctionsReturnValue.property/openTimer` also opens the app, as an assistant
would.
