#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

./gradlew connectedDebugAndroidTest --stacktrace
python3 scripts/check-connected-test-results.py
