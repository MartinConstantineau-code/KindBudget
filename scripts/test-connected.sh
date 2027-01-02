#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

results_dir="${CONNECTED_RESULTS_DIR:-app/build/outputs/androidTest-results/connected/debug}"
gradlew_bin="${GRADLEW_BIN:-./gradlew}"

rm -rf -- "$results_dir"
"$gradlew_bin" connectedDebugAndroidTest --stacktrace
python3 scripts/check-connected-test-results.py \
  --results-root "$results_dir" \
  --expectations scripts/connected-test-expectations.json \
  --label connectedDebugAndroidTest
