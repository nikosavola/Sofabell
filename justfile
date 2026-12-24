# justfile for Kellotus. Run `just` to see all recipes.

max_workers := env('JUST_MAX_WORKERS', '2')
sdk := env('ANDROID_HOME', env('ANDROID_SDK_ROOT', if os() == 'macos' { env('HOME') + '/Library/Android/sdk' } else { env('HOME') + '/Android/Sdk' }))
gradle := 'ANDROID_HOME="' + sdk + '" ./gradlew --max-workers=' + max_workers
adb := sdk + '/platform-tools/adb'
package := 'fi.nikosavola.kellotus'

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
    {{ gradle }} ktfmtCheck ktlintCheck detekt

# Run Android Lint
[group('lint')]
android-lint:
    {{ gradle }} :app:lintDebug

# Install prek hooks so format and lint run on every commit
[group('lint')]
install-pre:
    prek install

# Build the debug APK
[group('build')]
assemble:
    {{ gradle }} :app:assembleDebug

# Build the minified release APK and bundle, signed with the debug key when there is no keystore.properties
[group('build')]
assemble-release:
    {{ gradle }} :app:assembleRelease :app:bundleRelease

# Synthesize the cue sounds again
[group('build')]
cues:
    uv run tools/make_cues.py

# Run the unit and screen tests on the JVM
[group('test')]
test:
    {{ gradle }} :app:testDebugUnitTest

# Check every screen and task at several window and text sizes, and save frames to look at
[group('test')]
sweep:
    # A frame left by a screen that is gone would be mistaken for a current one.
    rm -rf app/build/screen-sweep app/build/journeys
    {{ gradle }} :app:testDebugUnitTest --tests "*ScreenSweepTest" --tests "*JourneyTest"
    @echo "Frames: app/build/screen-sweep/ and app/build/journeys/"

# Lint, test and build, matching CI
[group('test')]
verify: lint android-lint test assemble-release

# List connected devices
[group('device')]
devices:
    {{ adb }} devices -l

# Build and install the release APK
[group('device')]
install serial: assemble-release
    {{ adb }} -s "{{ serial }}" install -r app/build/outputs/apk/release/app-release.apk

# Launch the app
[group('device')]
launch serial:
    {{ adb }} -s "{{ serial }}" shell am start -n {{ package }}/.MainActivity

# Stream the app's logcat and crashes
[group('device')]
logcat serial:
    {{ adb }} -s "{{ serial }}" logcat -s AndroidRuntime System.err AudioHardening {{ package }}
