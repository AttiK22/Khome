#!/bin/sh
# idle.sh [package] [seconds] — frames KHome draws while nothing happens (must be 0, or 1 when the minute changes).
S="${KH_SERIAL:-emulator-5580}"; P="${1:-com.kiptv.home.dev}"; N="${2:-8}"
frames() { adb -s $S shell "dumpsys gfxinfo $P" | grep "Total frames rendered" | tr -dc 0-9; }
F1=$(frames); sleep $N; F2=$(frames)
echo "frames in $N s at rest: $((F2 - F1))"
