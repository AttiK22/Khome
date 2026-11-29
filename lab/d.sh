#!/bin/sh
# d.sh <serial> <adb args...>   (serial default from $KH_SERIAL)
exec adb -s "${KH_SERIAL:-emulator-5580}" "$@"
