# AGENTS.md

A single-module Compose app. `README.md` says what it does, and `just` lists the commands.

## Layout

- `timer/Session.kt` works out the phase and the time left from one start time. Nothing counts ticks, so nothing drifts.
- `timer/GymTimer.kt` holds the running session for the whole process. The screen, the service and the notification
  buttons all go through it.
- `timer/TimerService.kt` follows the session, plays the sounds and updates the notification.
- `cue/` has the sounds, `PlanStore.kt` the saved times, and `ui/` the two screens.

## Rules

- Android 17 mutes background sounds unless a foreground service was started with the app on screen. Call
  `startForeground` only from `onStartCommand`, and change the notification with `notify`. Starting it again from the
  background takes the right to play sounds away.
- No text in the interface. Use icons, digits and emoji. Every control still needs a content description.
- Orange is the set and blue is the rest, everywhere. The icon and the shape of the ring say the same without colour.
- The wheels move in steps of 5 seconds and keep their momentum. Material's `ScrollField` does not.
- Stop shows only while paused, in the app and in the notification, so that a stray tap can't lose the set count.
- `KellotusApp` loads the sounds at startup. `SoundPool` plays nothing for a sound that is still loading, and only logs
  `not READY`.
- A change to a screen needs a look at the frames from `just sweep`. The tap budgets in `JourneyTest` only go up on
  purpose.

## Checks on a device

The JVM tests don't cover sounds, notifications or the screen being off. For background sound, run
`adb shell cmd audio set-enable-hardening throw`, start the timer, leave the app, and look for the app's `CONTROL_AUDIO`
entry in `adb shell cmd appops get fi.nikosavola.kellotus`. A `rejectTime` there means the sound was muted.
