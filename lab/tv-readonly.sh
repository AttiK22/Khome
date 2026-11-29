#!/bin/sh
# tv-readonly.sh <adb-serial>   e.g.  ./tv-readonly.sh 192.168.1.140:5555
# Read-only round on a REAL TV: installs the "safe" probe (no Home activity, no services),
# reads what the TV exposes (other apps' rows, inputs, apps, settings screens, who is Home),
# saves the log in logs/, uninstalls the probe. Changes nothing on the TV.

cd "$(dirname "$0")"
S="$1"; [ -n "$S" ] || { echo "usage: $0 <adb-serial>"; exit 1; }
export KH_SERIAL="$S" KH_PKG=lab.khome.probe.safe KH_WAIT=6
A="adb -s $S"
OUT="logs/tv-$(echo "$S" | tr ':.' '__')-$(date +%Y%m%d-%H%M).txt"
{
  echo "== device"; $A shell 'getprop ro.product.brand; getprop ro.product.model; getprop ro.build.version.release; getprop ro.build.version.sdk; getprop ro.product.cpu.abilist; grep MemTotal /proc/meminfo'
  echo "== home"; $A shell 'cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME; cmd role get-role-holders android.app.role.HOME 2>&1; pm list packages -d 2>/dev/null | grep -i -E "launcher|setupwraith|tvrecommend"'
  echo "== system screens"; $A shell 'for a in android.settings.HOME_SETTINGS android.settings.ACCESSIBILITY_SETTINGS android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS android.settings.USAGE_ACCESS_SETTINGS android.settings.SETTINGS android.settings.WIFI_SETTINGS android.intent.action.ALL_APPS com.android.tv.action.VIEW_INPUTS; do echo "$a => $(cmd package resolve-activity --brief -a $a 2>&1 | tail -1)"; done'
  echo "== accessibility now"; $A shell 'settings get secure enabled_accessibility_services'
  $A install -r probe/probe/build/outputs/apk/safe/debug/probe-safe-debug.apk | tail -1
  $A shell "pm grant $KH_PKG android.permission.READ_TV_LISTINGS" 2>&1
  echo "== read"; ./p.sh read
  echo "== apps"; ./p.sh apps
  echo "== inputs"; ./p.sh inputs
  $A uninstall $KH_PKG | tail -1
} 2>&1 | tee "$OUT"
echo "saved: $OUT"
