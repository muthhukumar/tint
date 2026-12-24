#!/usr/bin/env bash
# Run the app's instrumented UI tests (app/src/androidTest) in apksim. No emulator needed.
#   scripts/ui-test.sh            all tests
#   scripts/ui-test.sh -e class dev.tint.reference.StackHostTest
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest -PtintLocal --console=plain -q
apksim --instrument app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk "$@" app/build/outputs/apk/debug/app-debug.apk
