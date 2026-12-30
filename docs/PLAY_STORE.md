# Play Store submission

The order Play Console asks for things, with the answers for this app. The rules were checked on 24 December 2026.

## Account and links

- The developer account is an organisation account, so production needs no closed test with 12 testers first.
- The app and the listing link to <https://nikosavola.github.io/Sofabell/privacy.html>. It is `Sofabell/privacy.html` in
  the public [nikosavola.github.io](https://github.com/nikosavola/nikosavola.github.io) repository. Leave GitHub Pages off
  here, because a site of this repository would take over the address.
- The foreground service form wants a link to a video, see [Foreground service](#foreground-service).

## App and first release

1. Create the app: name from `title.txt`, English (United States), app, free.
2. Upload the bundle to the internal testing track and keep the app signing key that Google makes, which is the
   default. See [RELEASING.md](RELEASING.md).
3. Fill in the store listing and the app content from the sections below.
4. Promote the release to production.

## Store listing

Everything is in `src/phone/fastlane/metadata/android/en-US/`, which F-Droid reads too.

| Field | File | Limit |
| --- | --- | --- |
| App name | `title.txt` | 30 characters |
| Short description | `short_description.txt` | 80 characters |
| Full description | `full_description.txt` | 4000 characters |
| Release notes | `changelogs/<versionCode>.txt` | 500 characters |
| App icon | `images/icon.png` | 512 x 512 |
| Feature graphic | `images/featureGraphic.png` | 1024 x 500, no alpha |
| Phone screenshots | `images/phoneScreenshots/` | 8, at least 4 of 1080 x 1920 |
| 7-inch tablet screenshots | `images/sevenInchScreenshots/` | 4 to 8 |
| 10-inch tablet screenshots | `images/tenInchScreenshots/` | 4 to 8 |

- Search terms: gym timer, interval timer, rest timer, workout timer, sets, HIIT and Tabata. Play searches the name and
  both descriptions, so each term is there once or twice in a normal sentence. Repeating them more, or listing them,
  breaks the [metadata policy](https://support.google.com/googleplay/android-developer/answer/9898842).
- Tags: pick the ones for workouts, timers and interval training that Play Console offers, up to five.
- Category: Health & Fitness. Contact email: the one of the developer account.
- The sources of the icon and the graphic are in `design/`. `just store-art` draws them again.
- The screenshots are from the release build on an Android 17 emulator, with the status bar in demo mode. The open
  notification in number 5 has the look of Android 16.
- Compare the texts and images in Play Console with these files at every release, because nothing copies them there.

## App content

| Form | Answer |
| --- | --- |
| Privacy policy | <https://nikosavola.github.io/Sofabell/privacy.html> |
| Ads | No |
| Advertising ID | No |
| App access | All of it is available without special access |
| Content rating | The category for all other app types. No to every question |
| Target audience | 13 and older. Including children would bring the Families policy for no benefit |
| Data safety | No data collected, no data shared |
| Health apps | Activity and Fitness |
| Government, news, financial features | No |
| EU trader status | The same as for the other apps of the account |
| Foreground service | Special use, see below |

Data safety only counts what leaves the phone. The app has no internet permission, and the settings stay in its
own storage. Android's backup of them goes to the user's own account, not to the developer.

Passing data to another app on the phone counts as sharing, and an assistant can read the state of the timer through the
[app functions](#app-functions). It only does so when the user asks it to, and the form leaves out transfers that the
user starts.

The health form is required for every app, with or without health features. The app does not record workouts, but it is
made for them and listed under Health & Fitness, so Activity and Fitness is the consistent answer. The description ends
with the "not a medical device" sentence that the health policy asks for.

## Permissions

None of these needs the permissions declaration form. Only the foreground service has a form of its own.

| Permission | Reason | Asked at runtime |
| --- | --- | --- |
| `FOREGROUND_SERVICE` | Keeps the timer going after leaving the app | No |
| `FOREGROUND_SERVICE_SPECIAL_USE` | The type of that service | No |
| `POST_NOTIFICATIONS` | The timer in the notifications and over other apps | Yes, at the first start |
| `POST_PROMOTED_NOTIFICATIONS` | The time left in the status bar, and the timer on the watch face | No |
| `WAKE_LOCK` | A sound on time with the screen off | No |
| `VIBRATE` | Vibration at the end of a set and a rest | No |

`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` in the merged manifest is private to the app and comes from AndroidX. The
app has no accessibility service, so that declaration doesn't apply. It also has no exact alarms, full-screen intents
or package queries, which have forms of their own.

Play lowers the visibility of apps that hold a wake lock in the background for two hours or more in a day, once it
happens in over 5% of sessions. The app holds one only while a timer runs, and releases it on pause.

## Foreground service

Type: special use, with "other" as the only use case to choose. The form has one field for the text, so the first release
has the three texts below in a shorter form. It opens from the error on the review page of the release, not from the app
content page.

Description:

```text
Sofabell is a gym interval timer. The user presses play to start a set timer and a rest timer that take turns. The foreground service keeps the two timers running and plays the sound the user chose at the end of each one, also while the screen is off or another app is open. It starts only when the user presses play or asks an assistant on the phone to start the timer, shows a notification with the time left and pause and skip buttons, and ends as soon as the user stops the timer.
```

Impact if the task is deferred or interrupted:

```text
The sound at the end of a set or a rest would come late or not at all. The user is exercising with the phone out of sight and relies on that sound to know when to stop and when to start again, so a delay of even a few seconds makes the timer useless.
```

Reason for not using another type:

```text
No other type fits. The app does not play media continuously, so mediaPlayback would be inaccurate. It uses no sensors or health data, so health does not apply. shortService ends after about three minutes, which is shorter than a workout.
```

The video has to show the steps that start the service. Record it on a phone, with the sound: press play, open another
app, wait for the sound and the card at the end of the set, open the notifications, turn the screen off and on, go back
to the app, pause and stop. Timers of 15 seconds keep it short. The first one is online at
<https://nikosavola.github.io/Sofabell/foreground-service.mp4>, from an emulator and without the sound.

## App functions

`TimerFunctionService` is exported for assistants, behind the system permission `BIND_APP_FUNCTION_SERVICE`. They can
start, pause, resume, skip, stop and read the timer. The library adds no permissions. Play has no form for this. The
watch app has the same service, although Google only documents app functions for phones.

Gemini only calls the functions of apps in its developer preview. Once the app exists in Play Console:

1. [Apply for the preview](https://connected.google.com/console/help/?apply).
2. Create a connected app in the [Connected Console](https://connected.google.com/console), with Android MCP as the
   connection type, and link it to the Play app. The category, the type and the link can't be changed later.
3. Fill in the app details below, before uploading a bundle with the functions. A bundle uploaded earlier is not picked
   up.
4. Upload the bundle to a testing track, submit the connected app and test it with Gemini on a phone.

| Field | Value |
| --- | --- |
| Icon | `src/phone/fastlane/metadata/android/en-US/images/icon.png` |
| Description | Starts and controls a gym timer in which a set and a rest take turns. |
| Capability | Start a set and rest timer with the lengths you want |
| Capability | Pause, resume, skip or stop the timer |
| Capability | Tell which set you are on and how much time is left |
| Example prompt | `@Sofabell start sets of 40 seconds with 20 seconds of rest` |
| Example prompt | `@Sofabell which set am I on?` |
| Example prompt | `Pause my timer in Sofabell` |
| Policy URL | <https://nikosavola.github.io/Sofabell/privacy.html> |
| Terms of Service URL | <https://nikosavola.github.io/Sofabell/terms.html> |

## Wear OS

The watch app goes into the same Play app as the phone app: same application id, same key and same listing, with a
bundle and a release track of its own. It works without a phone and doesn't talk to the phone app. Both can also be
released alone, so the watch app can follow later.

1. Finish the phone listing first. Every form in [App content](#app-content) counts for both.
2. Try the release build on a real watch. The emulator says nothing about how strong the vibration feels, or the battery.
3. Test and release > Advanced settings > Form factors: add Wear OS.
4. Upload `src/watch/fastlane/metadata/android/en-US/images/wearScreenshots/` as the Wear OS screenshots, and add the paragraph below to the full description.
   The review rejects a listing that doesn't mention the tile, or that leaves out the words "Wear OS".
5. Choose the Wear OS track in the menu at the top of the testing or production page, and upload the bundle from
   `just build-wear` there. The phone bundle stays on its own track.
6. Once a testing track has a release, opt in to Wear OS in Form factors and accept the review policy. Without it a
   production release is approved but never shown to anyone. The review of the watch app is separate from that of the
   phone app.

```text
ON YOUR WATCH

- Sofabell also runs on Wear OS, with no phone needed.
- Pick one vibration for the end of a set and another for the end of a rest, and feel which one it is without looking.
- Start and control the timer from a tile next to the watch face.
- The timer stays one tap away on the watch face.
```

The paragraph stays out of `src/phone/fastlane/`, because F-Droid shows that text too and has the watch app under an id
of its own.

| Requirement | State |
| --- | --- |
| Version code | 1000 more than the phone app, as every code can be used once per app |
| Target API level 35 or higher | 37 |
| Privacy policy in the app | In words at the end of the vibration list, as a watch often has no browser |
| Works without a phone | `com.google.android.wearable.standalone` is true |
| Black background, 48 dp icon on the splash screen | Yes |
| Ongoing activity on the watch face | Yes, if notifications are allowed |
| Tile | Starts, shows and controls the timer. The two last screenshots have it |
| Swipe right closes the screen | Yes, and the timer goes on |
| Always-on display | Thin outlines on black with the time, updated once a second. Google advises against seconds there, so if the review objects, make the minutes the default (`showsDimmedTime`) |
| Small round screens and large text | Checked at 192 and 227 dp by `WatchSweepTest` |
| Foreground service | Special use, with the same reasons as above. The video needs a part with the watch |

## Accessibility

Play has no accessibility requirement for publishing. Its pre-launch report tests for it, and Google's core app quality
guidelines have these minimums:

| Guideline | State |
| --- | --- |
| Touch targets of 48 dp | Checked at 7 window sizes by `ScreenSweepTest` |
| Contrast of 4.5 for small text and 3 for large text and icons | Checked in both themes by `AccessibilityTest` |
| A description for every control, different for each | Checked by `ScreenSweepTest` |
| Text at twice the size without cut-offs | Checked by `ScreenSweepTest` |
| Use without colour | The set and the rest also differ by icon, ring shape and vibration |
| Keyboard | Tab reaches every control of the setup screen, and the arrow keys turn the wheels. Checked by `SetupScreenTest` |
| Animations turned off | The ring stops waving and the countdown goes on |

`just a11y SERIAL` runs the checks of Google's Accessibility Scanner on every screen of a device or emulator.

## Technical requirements

| Requirement | State |
| --- | --- |
| Target API level 36 or higher | 37 |
| 16 KB memory pages | The native AndroidX libraries are aligned |
| 64-bit | Included |
| Large screens in any orientation | Checked for a tablet, landscape and split screen |

## Android TV

The TV app goes into the same Play app too, with a bundle and a release track of its own.

1. Test and release > Advanced settings > Form factors: add Android TV.
2. Upload `images/tvBanner.png` and `images/tvScreenshots/` from `src/tv/fastlane/metadata/android/en-US/`, and add the
   paragraph below to the full description.
3. Upload the bundle from `just build-tv` to the Android TV track.
4. Once a testing track has a release, opt in to Android TV in Form factors and accept the review policy.

```text
ON YOUR TV

- Sofabell also runs on Android TV, with digits you can read from across the room.
- The remote does everything, and leaving the app pauses the timer.
```

| [Requirement](https://developer.android.com/docs/quality-guidelines/tv-app-quality) | State |
| --- | --- |
| Version code | 2000 more than the phone app |
| Everything works with the arrows and OK | Yes, and what has the focus swaps its colours |
| Play button of the remote | Pauses and goes on |
| Banner with the name of the app | `design/tv-banner.svg` |
| No touchscreen needed | Declared as not required |
| Sound after leaving | None, because the timer pauses |
| Privacy policy in the app | In words behind the last button |

## Android XR

Headsets get the phone app from the normal track, because it needs nothing they lack. There is nothing to upload.

## Cars

Neither Android Auto nor Android Automotive is possible on Google Play. An app in a car has to be in one of the
[supported categories](https://developer.android.com/training/cars#supported-app-categories), and rule PC-1 of the
[car quality guidelines](https://developer.android.com/docs/quality-guidelines/car-app-quality) forbids features
outside them. A timer fits none.

- The `play` flavor has no `CAR_LAUNCHER` activity. With one, the review could reject the update for phones too.
- Don't mention Android Auto in the listing, which F-Droid shares.
- Android Automotive only runs apps from a trusted store such as Google Play, so there is no version for it.

## Sources

- [Foreground services](https://support.google.com/googleplay/android-developer/answer/13392821)
- [Privacy policy and app content](https://support.google.com/googleplay/android-developer/answer/9859455)
- [App functions with Gemini](https://developer.android.com/ai/appfunctions/create-manage-connected-apps)
- [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469)
- [Health apps declaration](https://support.google.com/googleplay/android-developer/answer/14738291)
- [Health content policy](https://support.google.com/googleplay/android-developer/answer/12261419)
- [Listing images](https://support.google.com/googleplay/android-developer/answer/9866151)
- [Testing for new personal accounts](https://support.google.com/googleplay/android-developer/answer/14151465)
- [Wear OS app quality](https://developer.android.com/docs/quality-guidelines/wear-app-quality)
- [Wear OS distribution](https://developer.android.com/training/wearables/packaging)
- [Core app quality](https://developer.android.com/docs/quality-guidelines/core-app-quality)
- [Wake locks](https://developer.android.com/google/play/vitals/excessive-wakelock)
