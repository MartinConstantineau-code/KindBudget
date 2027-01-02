#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

results_dir="app/build/outputs/androidTest-results/connected/debug"
gradlew_bin="${GRADLEW_BIN:-./gradlew}"

path=""
for component in app build outputs androidTest-results connected debug; do
  path="${path:+$path/}$component"
  if [ -L "$path" ]; then
    echo "Refusing to delete connected-test results: $path is a symlink" >&2
    exit 2
  fi
done

rm -rf -- "$results_dir"
"$gradlew_bin" connectedDebugAndroidTest --stacktrace
python3 scripts/check-connected-test-results.py \
  --results-root "$results_dir" \
  --expectations scripts/connected-test-expectations.json \
  --label connectedDebugAndroidTest
