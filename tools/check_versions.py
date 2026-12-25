"""Check that the apps, the F-Droid recipe, the changelog and the release tag agree on the version."""

import pathlib
import re
import sys

root = pathlib.Path(__file__).parent.parent


def find(pattern: str, text: str) -> str:
    return re.findall(pattern, text, re.MULTILINE)[-1]


gradle = (root / "app/build.gradle.kts").read_text()
recipe = (root / "metadata/fi.nikosavola.sofabell.yml").read_text()

name = find(r'versionName = "(.+)"', gradle)
code = find(r"versionCode = (\d+)", gradle)

problems = [
    f"{field} in the F-Droid recipe is {found}, the app has {wanted}"
    for field, wanted in {
        "versionName": name,
        "versionCode": code,
        "CurrentVersion": name,
        "CurrentVersionCode": code,
    }.items()
    if (found := find(rf"{field}: (.+)$", recipe)) != wanted
]
watch = (root / "wear/build.gradle.kts").read_text()
if find(r'versionName = "(.+)"', watch) != name:
    problems.append(f"the watch app is not at {name}")
# Play has both apps under one id, where every version code can be used once.
if find(r"versionCode = (\d+)", watch) != str(1000 + int(code)):
    problems.append(f"the version code of the watch app is not {1000 + int(code)}")
if not (root / f"fastlane/metadata/android/en-US/changelogs/{code}.txt").exists():
    problems.append(f"changelogs/{code}.txt is missing")
if len(sys.argv) > 1 and sys.argv[1] != f"v{name}":
    problems.append(f"the tag is {sys.argv[1]}, the app has v{name}")

sys.exit("\n".join(problems) or 0)
