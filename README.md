# Kellotus

A gym interval timer for Android. Set how long a set lasts and how long to rest, press play, and the two take turns
until you stop. A sound of your choice ends each one, so you can leave the phone on the floor.

| Setup | Sounds | Set | Paused rest | Over other apps | Notification |
| --- | --- | --- | --- | --- | --- |
| ![](docs/screenshots/setup.webp) | ![](docs/screenshots/sounds.webp) | ![](docs/screenshots/set.webp) | ![](docs/screenshots/paused.webp) | ![](docs/screenshots/card.webp) | ![](docs/screenshots/notification.webp) |

- Both times go from 5 seconds to 59:55, and are remembered with their sounds.
- The sound plays over your music, which gets quieter for a moment. The phone also vibrates.
- With the screen off or another app open, the timer goes on. The time left stays in the status bar, and a card
  with pause and skip pops up at every change.
- Skip ends a set early. Pause waits for as long as you like, and is also the way to stop.

It needs Android 13 or newer. The countdown in the status bar needs Android 16.

## Development

Run `just` to see all recipes. `just verify` does the same as CI, and `just install SERIAL` puts the release build on a
phone. It is signed with the debug key unless there is a `keystore.properties` with an upload key.

`just sweep` draws every screen at several window and text sizes, checks it for cut text, small targets and missing
labels, and carries out the common tasks while counting taps. The frames are in `app/build/screen-sweep` and
`app/build/journeys`.

The sounds are synthesized by `tools/make_cues.py`, run with `just cues`. The icons are
[Material Symbols](https://fonts.google.com/icons).
