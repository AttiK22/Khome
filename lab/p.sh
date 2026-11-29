#!/bin/sh
# p.sh <cmd> [extra am args]  — runs one probe command from a fresh start and prints its log lines.
S="${KH_SERIAL:-emulator-5580}"
adb -s $S logcat -c
adb -s $S shell "am force-stop ${KH_PKG:-lab.khome.probe}; am start -n ${KH_PKG:-lab.khome.probe}/lab.khome.probe.ProbeActivity --es cmd $* >/dev/null; sleep ${KH_WAIT:-3}"
adb -s $S logcat -d | grep -E "KHPROBE|KHFEED" | cut -c34-560
