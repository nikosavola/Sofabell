# F-Droid submission

F-Droid builds the app from the tagged source with `metadata/fi.nikosavola.sofabell.yml`. The texts and images come from
`fastlane/metadata/android/en-US/` of the tag. The rules were checked on 24 December 2026.

## Requirements

| Requirement | State |
| --- | --- |
| Public repository | Open, the repository is private |
| Six months of public development | Exempt, the author already has two apps on F-Droid |
| Free licence for code and assets | Apache 2.0, see the README for the icons and sounds |
| Only free dependencies from known repositories | AndroidX and kotlinx from Google and Maven Central |
| No tracking, ads or other anti-features | None |
| Release tags and literal version numbers | `vX.Y.Z`, and both numbers in `app/build.gradle.kts` |
| Texts, images and changelog in the repository | In `fastlane/` |
| Reproducible build | `Binaries` and `AllowedAPKSigningKeys` in the recipe |

With a reproducible build F-Droid publishes the APK with our signature after checking that its own build is the same. It
can't be turned on later, because the first published signature stays.

## Submission

1. Make the repository public and check that the release of the tag has `Sofabell-vX.Y.Z.apk`.
2. Build the tag from a clean clone on another machine without the key, and compare the hash of the unsigned APK with the
   one that CI prints for the same commit. They have to be the same.
3. Fork [fdroiddata](https://gitlab.com/fdroid/fdroiddata) and make a branch named `fi.nikosavola.sofabell`.
4. Copy the recipe to `metadata/`, without its first comment. Replace `__COMMIT__` with the full hash of the tag.
5. Run `fdroid rewritemeta fi.nikosavola.sofabell` and `fdroid lint fi.nikosavola.sofabell`.
6. Open a merge request titled `New app: Sofabell` with the default template.

After that every new tag is picked up by itself.

## Merge request text

```text
Sofabell is a gym interval timer. You set how long a set lasts and how long to rest, press play, and the two take turns until you stop. A sound of your choice ends each one, also with the screen off.

I wrote it because I wanted a timer for the gym with only two times to set, big digits and sounds that are easy to tell apart. The screens have no text, only icons and numbers. While it runs, a card with the time and buttons shows up over other apps, and on Android 16 the countdown stays in the status bar.

I'm the author, and I already maintain fi.nikosavola.clockifywear.fdroid and fi.nikosavola.immichwear on F-Droid.
```

## Local checks

`just fdroid` runs `fdroid lint` and the source scanner of fdroidserver on the last commit. CI does the same.

## Sources

- [Inclusion policy](https://f-droid.org/docs/Inclusion_Policy/)
- [Merge request template](https://gitlab.com/fdroid/fdroiddata/-/blob/master/.gitlab/merge_request_templates/Default.md)
- [Descriptions and images](https://f-droid.org/docs/All_About_Descriptions_Graphics_and_Screenshots/)
- [Reproducible builds](https://f-droid.org/docs/Reproducible_Builds/)
