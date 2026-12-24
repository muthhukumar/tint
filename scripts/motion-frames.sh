#!/usr/bin/env bash
# Catch an animation part-way in apksim: slow animations down, run one emu action, grab frames.
# Usage: scripts/motion-frames.sh OUT_PREFIX "emu action..." [delays...]
#   scripts/motion-frames.sh /tmp/open "tap 179 300" 0.3 0.8 4
#   scripts/motion-frames.sh /tmp/back "key back" 0.6 1.2
# Writes OUT_PREFIX-1.png ... (700 px tall). Animations stay 10x slower until you run
# scripts/motion-frames.sh --reset. The adb serial is read fresh from the emu state each run,
# because it changes on every relaunch.
set -euo pipefail
EMU=~/kit/scripts/emu
serial=$(python3 -c "import json;print(json.load(open('/tmp/emu/state.json'))['serial'])")
if [[ "${1:-}" == "--reset" ]]; then adb -s "$serial" shell settings put global animator_duration_scale 1; exit 0; fi
out=${1:?out prefix}; action=${2:?emu action}; shift 2
delays=("$@"); [[ ${#delays[@]} -eq 0 ]] && delays=(0.3 0.8 3)
adb -s "$serial" shell settings put global animator_duration_scale 10
# shellcheck disable=SC2086
$EMU $action >/dev/null
prev=0; i=1
for d in "${delays[@]}"; do
  sleep "$(python3 -c "print(max(0,$d-$prev))")"; prev=$d
  adb -s "$serial" exec-out screencap -p > "$out-$i.png"
  sips -Z 700 "$out-$i.png" >/dev/null; echo "$out-$i.png"; i=$((i+1))
done
