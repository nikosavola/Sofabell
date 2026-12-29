#!/usr/bin/env bash
# Lint the F-Droid recipes and scan the last commit with F-Droid's own tools.
set -euo pipefail

apps=(fi.nikosavola.sofabell fi.nikosavola.sofabell.wear fi.nikosavola.sofabell.tv)
root=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
fdroid() { uvx --quiet --from fdroidserver==2.4.5 fdroid "$@"; }

python3 "$root/tools/check_versions.py"

# The linter reads the known categories from fdroiddata.
git clone --quiet --depth 1 --filter=blob:none --sparse https://gitlab.com/fdroid/fdroiddata.git "$work/fdroiddata"
git -C "$work/fdroiddata" sparse-checkout set config
mkdir -p "$work/check/metadata"
cp -R "$work/fdroiddata/config" "$work/check/config"
for app in "${apps[@]}"; do
    sed -e '/^#/d' -e "s|__COMMIT__|$(git -C "$root" rev-parse HEAD)|" "$root/metadata/$app.yml" \
        > "$work/check/metadata/$app.yml"
done

cd "$work/check"
fdroid lint --format "${apps[@]}"

for app in "${apps[@]}"; do
    sed -i.bak "s|^Repo: .*|Repo: $root|" "metadata/$app.yml" && rm "metadata/$app.yml.bak"
done
# The scanner exits with 0 whatever it finds.
fdroid scanner --json "${apps[@]}" > scan.json 2> scan.log || true
cat scan.log
python3 - <<'PY'
import json
import pathlib
import sys

log = pathlib.Path("scan.log").read_text()
if "Could not scan" in log or "VCS error" in log:
    sys.exit("The scan did not finish")
found = [
    f"{level}: {message}"
    for builds in json.loads(pathlib.Path("scan.json").read_text() or "{}").values()
    for result in builds.values()
    for level in ("errors", "warnings")
    for message in result.get(level, [])
]
sys.exit("\n".join(found) or 0)
PY
echo "The recipes and the source are fine"
