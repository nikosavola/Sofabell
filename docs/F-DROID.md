# F-Droid submission

F-Droid builds the apps from the tagged source with the recipes in `metadata/`. The texts and images come from the
`fastlane/` folder of each flavor at the tag.

| | Phone | Watch |
| --- | --- | --- |
| Id | `fi.nikosavola.sofabell` | `fi.nikosavola.sofabell.wear` |
| Module and flavor | `app`, `phone` | `wear`, `watch` |
| Listing | `src/phone/fastlane/` | `src/watch/fastlane/` |
| Signed APK in the release | `Sofabell-vX.Y.Z.apk` | `Sofabell-wear-vX.Y.Z.apk` |

F-Droid has one listing per id. On Google Play both have the id of the phone app. With that one here, the website would
offer the watch APK to phones, because its version code is higher.

 The rules were checked on 24 December 2026.

## Requirements

| Requirement | State |
| --- | --- |
| Public repository | Yes, since 25 December 2026 |
| Six months of public development | Exempt, the author already has two apps on F-Droid |
| Free licence for code and assets | Apache 2.0, see the README for the icons and sounds |
| Only free dependencies from known repositories | AndroidX and kotlinx from Google and Maven Central |
| No tracking, ads or other anti-features | None |
| Release tags and literal version numbers | `vX.Y.Z`, and both numbers in the build file of each app |
| Texts, images and changelog in the repository | In `src/phone/` and `src/watch/` |
| Reproducible build | `Binaries` and `AllowedAPKSigningKeys` in the recipe |

With a reproducible build F-Droid publishes the APK with our signature after checking that its own build is the same. It
can't be turned on later, because the first published signature stays.

## Submission

1. Make the repository public and check that the release of the tag has both signed APKs.
2. Build the tag from a clean clone on another machine without the key, and compare the hash of the unsigned APK with the
   one that CI prints for the same commit. They have to be the same.
3. Fork [fdroiddata](https://gitlab.com/fdroid/fdroiddata) and make a branch for each app, named after its id. F-Droid
   wants one merge request per app.
4. Copy the recipe of the app to `metadata/`, without its first comment. Replace `__COMMIT__` with the full hash of the tag.
5. Run `fdroid rewritemeta` and `fdroid lint` with the id.
6. Push the branches and wait for the pipelines of the fork.
7. Open the merge requests, titled `New app: Sofabell` and `New app: Sofabell for Wear OS`, with the default template.
   Say first that the author maintains other apps on F-Droid. Wristbeat was closed in November 2026 for being too new.

After that every new tag is picked up by itself.

## Merge request text

```text
Sofabell is a gym interval timer. You set how long a set lasts and how long to rest, press play, and the two take turns until you stop. A sound of your choice ends each one, also with the screen off.

I wrote it because I wanted a timer for the gym with only two times to set, big digits and sounds that are easy to tell apart. The screens have no text, only icons and numbers. While it runs, a card with the time and buttons shows up over other apps, and on Android 16 the countdown stays in the status bar.

I'm the author, and I already maintain fi.nikosavola.clockifywear.fdroid and fi.nikosavola.immichwear on F-Droid.
```

```text
Sofabell for Wear OS is the watch app of Sofabell, a gym interval timer. The set and the rest each end with a vibration of their own, so you know which one it was without looking. A tile next to the watch face starts and controls the timer. It needs no phone and doesn't talk to the phone app.

It has an id of its own because it is a separate app for another kind of device. Under one id the website would offer the watch APK to phones.
```

## Local checks

`just fdroid` runs `fdroid lint` and the source scanner of fdroidserver on the last commit. CI does the same.

## Sources

- [Inclusion policy](https://f-droid.org/docs/Inclusion_Policy/)
- [Merge request template](https://gitlab.com/fdroid/fdroiddata/-/blob/master/.gitlab/merge_request_templates/Default.md)
- [Descriptions and images](https://f-droid.org/docs/All_About_Descriptions_Graphics_and_Screenshots/)
- [Reproducible builds](https://f-droid.org/docs/Reproducible_Builds/)
