# Releasing

## Release key

`kellotus-release.jks` in the root of the repository signs the releases, with its passwords in `keystore.properties`.
Git ignores both. Keep a copy of them outside this computer. Nobody can update an app installed from GitHub if the key
is lost.

The SHA-256 fingerprint of the certificate:

```text
5E:6E:A0:03:68:3F:05:C3:F3:90:DC:CE:38:94:87:33:5D:E5:2B:13:68:52:53:98:C1:CF:90:32:60:7A:37:00
```

Without `keystore.properties` a release build is unsigned.

## Certificates in the stores

| Source | Signed with |
| --- | --- |
| GitHub release | The release key |
| F-Droid | F-Droid's key |
| Google Play | Google's key. The release key is only the upload key |

Google makes its key when the app is created and keeps it, so there is no second key to look after, and Google can
replace a lost upload key. F-Droid signs its own builds, so a release doesn't depend on both APKs being the same. Apps
from GitHub, F-Droid and Play can't update each other. Changing between them needs an uninstall.

## Developer verification

Android only installs apps of verified developers without extra steps, first in a few countries and from 2027 in all of
them. Creating the app in Play Console registers the package name with Google's key. Add the release key by hand:

1. Open Android developer verification in Play Console.
2. Open `fi.nikosavola.sofabell`, or register it as a new package name.
3. Add the fingerprint above as a key.

## New version

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`. F-Droid reads them as text, so keep them literal.
2. Do the same in `wear/build.gradle.kts` and `tv/build.gradle.kts`, with the same name and 1000 and 2000 more as the code.
3. Write `changelogs/<versionCode>.txt` in the listings, in `fastlane/metadata/android/en-US/` of `src/phone/`,
   `src/watch/` and `src/tv/`.
4. Change the versions in all recipes in `metadata/`.
5. Commit, tag the commit `vX.Y.Z` and push both.

`.github/workflows/release.yml` checks that the versions match, builds from the tag and makes a GitHub release with
the signed APK, the bundle for Play and the R8 mapping of the phone, watch and TV app, and the APK for Android 11.
Upload the bundles to Play by hand, each to its own track.

`gh workflow run release.yml -f tag=vX.Y.Z` does the same for an existing tag without publishing, and prints the hashes
of the files.

## Secrets of the workflow

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | The key file in base64 |
| `ANDROID_KEYSTORE_PASSWORD` | `storePassword` |
| `ANDROID_KEY_ALIAS` | `keyAlias` |
| `ANDROID_KEY_PASSWORD` | `keyPassword` |

`just release-secrets` sets them from the local files.
