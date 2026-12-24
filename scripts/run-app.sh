#!/usr/bin/env bash
# Build the reference app and launch it in apksim.
#   scripts/run-app.sh              debug build, default phone
#   scripts/run-app.sh release      minified release build (use this to judge motion and scrolling)
#   DEVICE="320x640@2" FONT=1.3 scripts/run-app.sh   small screen, large text
set -euo pipefail
cd "$(dirname "$0")/.."
variant="${1:-debug}"
task="assembleDebug"; apk="app/build/outputs/apk/debug/app-debug.apk"
if [[ "$variant" == "release" ]]; then task="assembleRelease"; apk="app/build/outputs/apk/release/app-release.apk"; fi
./gradlew ":app:$task" -PtintLocal --console=plain -q
args=""
[[ -n "${DEVICE:-}" ]] && args="--device $DEVICE"
[[ -n "${FONT:-}" ]] && args="$args --font-scale $FONT"
EMU_APKSIM_ARGS="$args" ~/kit/scripts/emu launch "$apk"
~/kit/scripts/emu wait "Today" 20
