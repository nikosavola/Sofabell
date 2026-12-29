# justfile for Sofabell. Run `just` to see all recipes.

max_workers := env('JUST_MAX_WORKERS', '2')
sdk := env('ANDROID_HOME', env('ANDROID_SDK_ROOT', if os() == 'macos' { env('HOME') + '/Library/Android/sdk' } else { env('HOME') + '/Android/Sdk' }))
gradle := 'ANDROID_HOME="' + sdk + '" ./gradlew --max-workers=' + max_workers
adb := sdk + '/platform-tools/adb'
package := 'fi.nikosavola.sofabell'
store_images := 'src/phone/fastlane/metadata/android/en-US/images'

# List available recipes
default:
    @just --list

# Format the Kotlin sources and build scripts
[group('lint')]
format:
    {{ gradle }} ktfmtFormat

# Run ktfmt, ktlint and detekt
[group('lint')]
lint:
    python3 tools/check_versions.py
    {{ gradle }} ktfmtCheck ktlintCheck detekt

# Run Android Lint
[group('lint')]
android-lint variant='android-13':
    {{ gradle }} -Pvariant={{ trim_start_match(variant, 'variant=') }} lintPhoneDebug :wear:lintWatchDebug :core:lintDebug :tv:lintTvDebug :ui:lintDebug

# Install prek hooks so format and lint run on every commit
[group('lint')]
install-pre:
    prek install

# Build the debug APK
[group('build')]
assemble:
    {{ gradle }} :app:assemblePhoneDebug

# Build the release APK and bundle, unsigned without keystore.properties. For older phones: variant=android-11
[group('build')]
build variant='android-13':
    {{ gradle }} -Pvariant={{ trim_start_match(variant, 'variant=') }} :app:assemblePhoneRelease :app:bundlePhoneRelease

# Build the APK of the watch app and its bundle for Play, unsigned without keystore.properties
[group('build')]
build-wear:
    {{ gradle }} :wear:assembleWatchRelease :wear:bundlePlayRelease

# Build the APK of the TV app and its bundle for Play, unsigned without keystore.properties
[group('build')]
build-tv:
    {{ gradle }} :tv:assembleTvRelease :tv:bundlePlayRelease

# Synthesize the cue sounds again
[group('build')]
cues:
    uv run tools/make_cues.py

# Draw the store icon, the feature graphic and the TV banner from their sources in design/
[group('store')]
store-art:
    rsvg-convert design/icon.svg | magick - -define png:color-type=6 {{ store_images }}/icon.png
    rsvg-convert design/feature-graphic.svg | magick - -alpha off -define png:color-type=2 {{ store_images }}/featureGraphic.png
    rsvg-convert design/tv-banner.svg | magick - -alpha off -define png:color-type=2 tv/src/main/res/drawable-xhdpi/banner.png
    rsvg-convert --zoom 2 design/tv-banner.svg | magick - -alpha off -define png:color-type=2 tv/src/main/res/drawable-xxxhdpi/banner.png
    rsvg-convert --zoom 4 design/tv-banner.svg | magick - -alpha off -define png:color-type=2 src/tv/fastlane/metadata/android/en-US/images/tvBanner.png

# Lint the F-Droid recipes and scan the last commit like F-Droid does
[group('store')]
fdroid:
    tools/fdroid_check.sh

# Copy the release key to the secrets of the GitHub repository, for the release workflow
[group('store')]
release-secrets:
    #!/usr/bin/env bash
    set -euo pipefail
    value() { sed -n "s/^$1=//p" keystore.properties; }
    base64 < "$(value storeFile)" | gh secret set ANDROID_KEYSTORE_BASE64
    value storePassword | tr -d '\n' | gh secret set ANDROID_KEYSTORE_PASSWORD
    value keyAlias | tr -d '\n' | gh secret set ANDROID_KEY_ALIAS
    value keyPassword | tr -d '\n' | gh secret set ANDROID_KEY_PASSWORD

# Run the unit and screen tests on the JVM
[group('test')]
test variant='android-13':
    {{ gradle }} -Pvariant={{ trim_start_match(variant, 'variant=') }} testPhoneDebugUnitTest :tv:testTvDebugUnitTest :wear:testWatchDebugUnitTest :core:testDebugUnitTest

# Check every screen and task at several window and text sizes, and save frames to look at
[group('test')]
sweep:
    # A frame left by a screen that is gone would be mistaken for a current one.
    rm -rf app/build/screen-sweep app/build/journeys tv/build/screen-sweep wear/build/screen-sweep
    {{ gradle }} :app:testPhoneDebugUnitTest --tests "*ScreenSweepTest" --tests "*JourneyTest"
    {{ gradle }} :wear:testWatchDebugUnitTest --tests "*WatchSweepTest"
    {{ gradle }} :tv:testTvDebugUnitTest --tests "*TvScreenTest"
    @echo "Frames: app/build/screen-sweep/, app/build/journeys/, tv/build/screen-sweep/ and wear/build/screen-sweep/"

# Run Google's accessibility checks and call the app functions, on a device or emulator with Android 16 or newer
[group('test')]
a11y serial:
    ANDROID_SERIAL="{{ serial }}" {{ gradle }} :app:connectedPhoneDebugAndroidTest

# Lint, test and build as in CI, except for the F-Droid recipes
[group('test')]
verify: lint android-lint test build build-tv build-wear (android-lint 'android-11') (test 'android-11') (build 'android-11')

# List connected devices
[group('device')]
devices:
    {{ adb }} devices -l

# Build and install the release APK, signed with the debug key when there is no keystore.properties
[group('device')]
install serial variant='android-13': (build variant) (install-built serial 'app' 'phone')

# Build and install the release APK of the watch app
[group('device')]
install-wear serial: build-wear (install-built serial 'wear' 'watch')

# Build and install the release APK of the TV app
[group('device')]
install-tv serial: build-tv (install-built serial 'tv' 'tv')

[private]
install-built serial module flavor:
    #!/usr/bin/env bash
    set -euo pipefail
    outputs={{ module }}/build/outputs/apk/{{ flavor }}/release
    apk=$outputs/{{ module }}-{{ flavor }}-release.apk
    if [ ! -f keystore.properties ]; then
        apk={{ module }}/build/{{ module }}-release-debugkey.apk
        "$(ls -d "{{ sdk }}"/build-tools/* | sort -V | tail -1)/apksigner" sign \
            --ks ~/.android/debug.keystore --ks-pass pass:android \
            --out "$apk" "$outputs/{{ module }}-{{ flavor }}-release-unsigned.apk"
    fi
    {{ adb }} -s "{{ serial }}" install -r "$apk"

# Launch the app
[group('device')]
launch serial:
    {{ adb }} -s "{{ serial }}" shell am start -n {{ package }}/.MainActivity

# Stream the app's logcat and crashes
[group('device')]
logcat serial:
    {{ adb }} -s "{{ serial }}" logcat -s AndroidRuntime System.err AudioHardening {{ package }}
