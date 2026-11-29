#!/bin/sh
# page.sh <setup|settings|inputs|notifications|quick>  — development build only: opens KHome on that page.
adb -s "${KH_SERIAL:-emulator-5580}" shell "am start -n com.kiptv.home.dev/com.kiptv.home.HomeActivity --es page $1 >/dev/null; sleep ${2:-2}"
