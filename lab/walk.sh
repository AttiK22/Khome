#!/bin/sh
# walk.sh [package] — the same 40 arrows as khome-measure.sh on the device in KH_SERIAL, then the per-phase split.
S="${KH_SERIAL:-emulator-5580}"; P="${1:-com.kiptv.home}"
adb -s $S shell "dumpsys gfxinfo $P reset" >/dev/null 2>&1
adb -s $S shell "for r in 1 2; do for k in 22 22 22 22 21 21 20 22 22 20 20 21 20 22 19 19 19 19 21 21; do input keyevent \$k; done; done" 2>/dev/null
sleep 1
adb -s $S shell "dumpsys gfxinfo $P framestats" 2>/dev/null | python3 "$(dirname "$0")/phases.py"
