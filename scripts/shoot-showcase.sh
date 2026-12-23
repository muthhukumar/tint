#!/usr/bin/env bash
# Screenshot the design showcase at desktop width and inside a 390px iframe
# (Chrome won't size a headless window below ~500px, so phone width goes through an iframe).
# Usage: scripts/shoot-showcase.sh [out_dir] [hash ...]   e.g. scripts/shoot-showcase.sh /tmp/shots light dark
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PAGE="file://$ROOT/design/showcase/index.html"
OUT="${1:-${TMPDIR:-/tmp}/showcase-shots}"; shift || true
HASHES=("$@"); [ ${#HASHES[@]} -eq 0 ] && HASHES=(light dark)
CHROME="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
H="${HEIGHT:-2600}"
mkdir -p "$OUT"
for h in "${HASHES[@]}"; do
  "$CHROME" --headless=new --run-all-compositor-stages-before-draw --disable-gpu --hide-scrollbars --window-size=1500,$H \
    --virtual-time-budget=6000 --screenshot="$OUT/desk-$h.png" "$PAGE#$h" 2>/dev/null
  printf '<body style="margin:0;background:#333"><iframe src="%s#%s" style="width:390px;height:%spx;border:0;display:block"></iframe>' "$PAGE" "$h" "$H" > "$OUT/frame-$h.html"
  "$CHROME" --headless=new --run-all-compositor-stages-before-draw --disable-gpu --hide-scrollbars --allow-file-access-from-files \
    --window-size=600,$H --virtual-time-budget=6000 --screenshot="$OUT/phone-$h.png" "file://$OUT/frame-$h.html" 2>/dev/null
done
# Print page console errors, if any (no output means none)
"$CHROME" --headless=new --run-all-compositor-stages-before-draw --disable-gpu --enable-logging=stderr --v=0 --virtual-time-budget=4000 \
  --dump-dom "$PAGE#${HASHES[0]}" 2>&1 >/dev/null | grep -E 'CONSOLE|Uncaught' || true
ls "$OUT"/*.png
