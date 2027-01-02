#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

assert_synthetic_emulator_host() {
  local variable="$1"
  local value="${!variable:-}"
  case "$value" in
    localhost:*|127.0.0.1:*|0.0.0.0:*|::1:*|"[::1]":*)
      ;;
    *)
      echo "Refusing shared-repository tests: $variable is not a local synthetic emulator host (got '${value:-unset}')." >&2
      exit 2
      ;;
  esac
}

assert_synthetic_emulator_host FIRESTORE_EMULATOR_HOST
assert_synthetic_emulator_host FIREBASE_AUTH_EMULATOR_HOST

GRADLE_JAVA_HOME="${GRADLE_JAVA_HOME:-${JAVA21_HOME:-$HOME/tools/jdk21}}"
ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"

if [ ! -x "$GRADLE_JAVA_HOME/bin/java" ]; then
  echo "Set GRADLE_JAVA_HOME or JAVA21_HOME to a JDK installation supported by Android Gradle." >&2
  exit 2
fi

export JAVA_HOME="$GRADLE_JAVA_HOME"
export ANDROID_HOME
export ANDROID_SDK_ROOT
export PATH="$GRADLE_JAVA_HOME/bin:/usr/local/bin:/usr/bin:/bin"

results_dir="app/build/test-results/testDebugUnitTest"
report_dir="app/build/reports/tests/testDebugUnitTest"
rm -rf -- "$results_dir" "$report_dir"

./gradlew --no-build-cache :app:testDebugUnitTest \
  --tests com.example.FirestoreKindBudgetRepositoryBehaviorTest \
  --tests com.example.LocalKindBudgetRepositoryBehaviorTest \
  --tests com.example.FirestorePersonalFinanceRepositoryBehaviorTest \
  --tests com.example.LocalPersonalFinanceRepositoryBehaviorTest \
  --stacktrace

python3 scripts/check-connected-test-results.py \
  --results-root "$results_dir" \
  --expectations scripts/shared-repository-test-expectations.json \
  --label shared-repository-emulator
