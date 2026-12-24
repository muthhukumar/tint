#!/usr/bin/env bash
# Screenshot the component lab in design/showcase/index.html with every component set to variant 0, 1 and 2,
# and with interactions applied (error state, search typed, select open, flashcard answer, PIN digits, etc.).
# Usage: scripts/shoot-lab.sh OUT_DIR [mode]      (mode: dark or light, default dark)
# Output: OUT_DIR/lab-<n>-<mode>.png, one tall image per variant index, showing only the lab section.
# HEIGHT=<px> sets the window height (default 5900); raise it when the lab grows, or the bottom is cut off.
# Animations are made instant in the test copy: headless Chrome stops painting partway through WAAPI
# animations, which makes cards look faded or half-drawn even though the page is fine.
set -euo pipefail
OUT=${1:?out dir}; MODE=${2:-dark}
ROOT=$(cd "$(dirname "$0")/.." && pwd); SRC=$ROOT/design/showcase/index.html
CHROME="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
mkdir -p "$OUT"
for n in 0 1 2; do
  python3 - "$SRC" "$OUT/lab-$n.html" "$n" <<'EOF'
import sys
src,dst,n=sys.argv[1],sys.argv[2],int(sys.argv[3])
s=open(src).read()
noanim='<style>*,*::before,*::after{transition:none!important;animation-duration:0s!important}</style><script>const __oa=Element.prototype.animate;Element.prototype.animate=function(k,o){o=typeof o==="object"?{...o,duration:0,delay:0}:0;return __oa.call(this,k,o)};</script>'
run="""<script>setTimeout(()=>{const T=window.__lab;T.CG.forEach(c=>T.pickC(c.k,c.o[Math.min(N,c.o.length-1)][0]));
setTimeout(()=>{const q=(k,s)=>document.querySelector(`[data-cd="${k}"] ${s}`),cl=(k,s)=>{const e=q(k,s);e&&e.click()};
const a=q('c_field','[data-f=amt]');a.value='5000';a.dispatchEvent(new Event('input'));
if(N===2)cl('c_search','[data-xo]');const si=q('c_search','input');si.value='la';si.dispatchEvent(new Event('input'));
cl('c_select','[data-tg]');cl('c_flash','[data-fs]');cl('c_pin','[data-k="2"]');cl('c_pin','[data-k="5"]');
cl('c_task','[data-tk="1"]');cl('c_dl','[data-dl="0"]');cl('c_tabs','[data-tab="1"]');cl('c_chips','[data-k="travel"]');
q('c_slider','.xsl').classList.add('drag');if(N===1)cl('c_time','[data-md=m]');
document.querySelectorAll('body>header,body>main,body>section:not(#lab),body>footer').forEach(e=>e.style.display='none')},700)},500)</script></body>""".replace('N',str(n))
assert '<script>\n{' in s and 'window.__tint={' in s, 'page structure changed: update scripts/shoot-lab.sh'
s=s.replace('<script>\n{',noanim+'<script>\n{',1).replace('window.__tint={','window.__lab={CG,pickC};window.__tint={',1).replace('</body>',run)
open(dst,'w').write(s)
EOF
  PROF=$(mktemp -d)
  "$CHROME" --headless=new --run-all-compositor-stages-before-draw --user-data-dir="$PROF" --hide-scrollbars --window-size=1500,${HEIGHT:-5900} \
    --virtual-time-budget=2600 --screenshot="$OUT/lab-$n-$MODE.png" "file://$OUT/lab-$n.html#$MODE" >/dev/null 2>&1
  rm -rf "$PROF"; echo "$OUT/lab-$n-$MODE.png"
done
