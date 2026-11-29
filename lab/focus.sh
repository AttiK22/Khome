#!/bin/sh
# focus.sh — the app that has the focus in KHome (debug builds log every focus change with the tag KHOME).
adb -s "${KH_SERIAL:-emulator-5580}" logcat -d -s KHOME | grep "focus " | tail -1 | sed 's/.*focus //'
