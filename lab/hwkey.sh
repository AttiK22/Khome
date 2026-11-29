#!/bin/sh
# hwkey.sh <linux-keycode> [hold-seconds]  — presses a key through a virtual "real" remote (uinput),
# so it takes the same road as a physical remote (adb "input keyevent" skips accessibility filters).
# Timing comes from this side of the pipe: the tool's own "delay" back-dates the key down and the
# system then reads every press as a long press.
# 172=HOME 103=UP 108=DOWN 105=LEFT 106=RIGHT 353=OK 158=BACK
CODE=$1; HOLD=${2:-0.08}
{
  echo '{"id":1,"command":"register","name":"KH Lab Remote","vid":6353,"pid":1,"bus":"usb","configuration":[{"type":100,"data":[1]},{"type":101,"data":[102,172,103,108,105,106,28,158,353]}]}'
  sleep ${KH_REG_WAIT:-1.5}
  echo "{\"id\":1,\"command\":\"inject\",\"events\":[1,$CODE,1,0,0,0]}"
  sleep $HOLD
  echo "{\"id\":1,\"command\":\"inject\",\"events\":[1,$CODE,0,0,0,0]}"
  sleep 0.6
} | adb -s "${KH_SERIAL:-emulator-5580}" shell uinput -
