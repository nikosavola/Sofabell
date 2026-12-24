# Releasing

## Release key

`kellotus-release.jks` in the root of the repository signs the releases, with its passwords in `keystore.properties`.
Git ignores both. Keep a copy of them outside this computer. Nobody can update an installed app from GitHub or F-Droid
if the key is lost.

The SHA-256 fingerprint of the certificate:

```text
5E:6E:A0:03:68:3F:05:C3:F3:90:DC:CE:38:94:87:33:5D:E5:2B:13:68:52:53:98:C1:CF:90:32:60:7A:37:00
```

Without `keystore.properties` a release build is unsigned.

## Certificates in the stores

| Source | Signed with |
| --- | --- |
| GitHub release | The release key |
| F-Droid | The release key, after F-Droid has built the same APK |
| Google Play | Google's key by default. The release key is then only the upload key |

Google makes its key when the app is created and never hands it out, so an APK can't be signed with it outside Play. An
app from Play and one from F-Droid then can't update each other. To have one certificate everywhere, choose Change key
on the Play app signing page and give Play a copy of the release key. That is possible until the first release to open
testing or production, and leaves out Google's quantum-safe signature.

## Developer verification

Android only installs apps of verified developers without extra steps, first in a few countries and from 2027 in all of
them. Creating the app in Play Console registers the package name with Google's key. Add the release key by hand:

1. Open Android developer verification in Play Console.
2. Open `fi.nikosavola.kellotus`, or register it as a new package name.
3. Add the fingerprint above as a key.

## New version

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`. F-Droid reads them as text, so keep them literal.
2. Write `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.
3. Change the versions in `metadata/fi.nikosavola.kellotus.yml`.
4. Commit, tag the commit `vX.Y.Z` and push both.

`.github/workflows/release.yml` checks that the versions match, builds from the tag and makes a GitHub release with
the signed APK, the bundle for Play and the R8 mapping. Upload the bundle to Play by hand.

## Secrets of the workflow

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | The key file in base64 |
| `ANDROID_KEYSTORE_PASSWORD` | `storePassword` |
| `ANDROID_KEY_ALIAS` | `keyAlias` |
| `ANDROID_KEY_PASSWORD` | `keyPassword` |

`just release-secrets` sets them from the local files.
