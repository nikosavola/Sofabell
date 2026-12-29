"""Check that the apps, the F-Droid recipes, the changelogs and the release tag agree on the version."""

import pathlib
import re
import sys

root = pathlib.Path(__file__).parent.parent


def find(pattern: str, text: str) -> str:
    return re.findall(pattern, text, re.MULTILINE)[-1]


def check(module: str, listing: str, app_id: str) -> tuple[str, int, list[str]]:
    gradle = (root / module / "build.gradle.kts").read_text()
    recipe = (root / f"metadata/{app_id}.yml").read_text()
    name = find(r'versionName = "(.+)"', gradle)
    code = find(r"versionCode = (\d+)", gradle)
    wanted = {"versionName": name, "versionCode": code, "CurrentVersion": name, "CurrentVersionCode": code}
    problems = [
        f"{field} in the recipe of {app_id} is {found}, the app has {value}"
        for field, value in wanted.items()
        if (found := find(rf"{field}: (.+)$", recipe)) != value
    ]
    changelog = f"src/{listing}/fastlane/metadata/android/en-US/changelogs/{code}.txt"
    if not (root / changelog).exists():
        problems.append(f"{changelog} is missing")
    return name, int(code), problems


name, code, problems = check("app", "phone", "fi.nikosavola.sofabell")
watch_name, watch_code, watch_problems = check("wear", "watch", "fi.nikosavola.sofabell.wear")
problems += watch_problems
if watch_name != name:
    problems.append(f"the watch app is at {watch_name}, the phone app at {name}")
# Play has both apps under one id, where every version code can be used once.
if watch_code != 1000 + code:
    problems.append(f"the version code of the watch app is not {1000 + code}")
# The TV app has no recipe and no listing until its first release.
tv = (root / "tv/build.gradle.kts").read_text()
if find(r'versionName = "(.+)"', tv) != name:
    problems.append(f"the TV app is not at {name}")
if int(find(r"versionCode = (\d+)", tv)) != 2000 + code:
    problems.append(f"the version code of the TV app is not {2000 + code}")
if len(sys.argv) > 1 and sys.argv[1] != f"v{name}":
    problems.append(f"the tag is {sys.argv[1]}, the app has v{name}")

sys.exit("\n".join(problems) or 0)
