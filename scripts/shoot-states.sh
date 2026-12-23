#!/usr/bin/env bash
# Screenshot interactive states of design/showcase/index.html by injecting a click script per state,
# crop the phone and tile all states into one contact sheet per mode.
# Usage: scripts/shoot-states.sh OUT_DIR [mode ...]     (modes default: light dark)
# States live in scripts/states/*.js — each file is JS run 600ms after load (the page exposes window.__tint
# helpers for this). Crop box assumes the phone sits top-left at 1500px wide (CROP="h w y x" to override).
# ONLY="04 05" limits the run to states whose file names start with those prefixes.
# --run-all-compositor-stages-before-draw is required: without it headless Chrome stops painting after ~1s of
# virtual time and captures a stale frame (sheets look half-open), which looks like a bug but is not.
# Each shot uses a fresh browser profile so saved picks never leak between states.
set -euo pipefail
OUT=${1:?out dir}; shift || true; MODES=${*:-light dark}
ROOT=$(cd "$(dirname "$0")/.." && pwd); SRC=$ROOT/design/showcase/index.html
CHROME="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
read -r CH CW CY CX <<<"${CROP:-758 364 295 145}"
mkdir -p "$OUT"
STATES=(); for js in "$ROOT"/scripts/states/*.js; do k=$(basename "$js" .js); if [ -n "${ONLY:-}" ]; then ok=0; for p in $ONLY; do [[ $k == $p* ]] && ok=1; done; [ $ok = 1 ] || continue; fi; STATES+=("$js"); done
for js in "${STATES[@]}"; do k=$(basename "$js" .js)
  python3 -c "import sys;s=open(sys.argv[1]).read();open(sys.argv[3],'w').write(s.replace('</body>','<script>setTimeout(()=>{'+open(sys.argv[2]).read()+'},600)</script></body>'))" "$SRC" "$js" "$OUT/t-$k.html"
  for m in $MODES; do
    PROF=$(mktemp -d)   # fresh profile: picks persist in localStorage and must not leak between states
    "$CHROME" --headless=new --run-all-compositor-stages-before-draw --user-data-dir="$PROF" --hide-scrollbars --window-size=1500,1150 --virtual-time-budget=4000 --screenshot="$OUT/$k-$m.png" "file://$OUT/t-$k.html#$m" >/dev/null 2>&1
    sips -c "$CH" "$CW" --cropOffset "$CY" "$CX" "$OUT/$k-$m.png" --out "$OUT/c-$k-$m.png" >/dev/null; rm -rf "$PROF"
  done; done
for m in $MODES; do n=0; { echo "<body style='margin:0;background:#888;display:flex;flex-wrap:wrap;gap:6px;padding:6px'>"
  for js in "${STATES[@]}"; do k=$(basename "$js" .js); echo "<img src='c-$k-$m.png' width=$CW>"; n=$((n+1)); done; echo "</body>"; } > "$OUT/sheet-$m.html"
  "$CHROME" --headless=new --run-all-compositor-stages-before-draw --hide-scrollbars --window-size=$(( (n<8?n:8)*(CW+6)+6 )),$(( ((n+7)/8)*(CH+6)+6 )) --screenshot="$OUT/sheet-$m.png" "file://$OUT/sheet-$m.html" >/dev/null 2>&1
  echo "$OUT/sheet-$m.png"; done
