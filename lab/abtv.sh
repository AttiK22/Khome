#!/bin/sh
# abtv.sh "<switches>" [label] — on the TV in KH_SERIAL: the lab build started fresh with those effects off, then the
# same walk as khome-measure.sh twice; prints the per-phase split (lab/phases.py). Leaves the real Home alone.
S="${KH_SERIAL:-192.168.1.140:5555}"; A="adb -s $S"; P=com.kiptv.home.lab
$A shell "am force-stop $P" 2>/dev/null
$A shell "am start -n $P/com.kiptv.home.HomeActivity --es lab '$1'" >/dev/null 2>&1
sleep 7
for r in 1 2; do
  $A shell "dumpsys gfxinfo $P reset" >/dev/null 2>&1
  $A shell "for r in 1 2; do for k in 22 22 22 22 21 21 20 22 22 20 20 21 20 22 19 19 19 19 21 21; do input keyevent \$k; done; done" 2>/dev/null
  sleep 1
  printf "%-22s " "${2:-[$1]}"; $A shell "dumpsys gfxinfo $P framestats" 2>/dev/null | python3 "$(dirname "$0")/phases.py"
done
