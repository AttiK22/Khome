#!/bin/sh
# tv-home-test.sh <adb-serial> begin|log|end     — Home-key round on a REAL TV, with the owner in front of it.
#   begin : notes the TV's state, installs the full probe, switches ITS accessibility service on
#           (keeping the services that were already on). From here: press Home on the real remote.
#   log   : prints what the probe saw since the last call (keys, who is in front).
#   end   : puts the accessibility setting back exactly as it was, uninstalls the probe, shows the state again.
cd "$(dirname "$0")"
S="$1"; CMD="$2"; [ -n "$S" ] && [ -n "$CMD" ] || { echo "usage: $0 <adb-serial> begin|log|end"; exit 1; }
A="adb -s $S"; TAGF="logs/tv-$(echo "$S" | tr ':.' '__')"
SVC=lab.khome.probe/lab.khome.probe.HomeKeyService
state() {
  $A shell 'cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME | grep -v "priority="; echo "resolved: $(cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -1)"; echo "role: $(cmd role get-role-holders android.app.role.HOME 2>&1)"; echo "a11y: $(settings get secure enabled_accessibility_services) enabled=$(settings get secure accessibility_enabled)"; dumpsys activity activities | grep topResumedActivity'
}
case "$CMD" in
  begin)
    echo "== state before"; state | tee "$TAGF-home-before.txt"
    $A shell 'settings get secure enabled_accessibility_services' | tr -d '\r' > "$TAGF-a11y-before.txt"
    $A shell 'settings get secure accessibility_enabled' | tr -d '\r' > "$TAGF-a11y-enabled-before.txt"
    $A install -r probe/probe/build/outputs/apk/full/debug/probe-full-debug.apk | tail -1
    OLD=$(cat "$TAGF-a11y-before.txt"); [ "$OLD" = "null" ] && OLD=""
    NEW="$SVC"; [ -n "$OLD" ] && NEW="$OLD:$SVC"
    $A shell "settings put secure enabled_accessibility_services '$NEW'; settings put secure accessibility_enabled 1"
    $A logcat -c
    echo "== state now"; state
    ;;
  log)
    $A logcat -d | grep -E "KHPROBE" | cut -c1-19,34-220 | awk '!/repeat=[2-9]|repeat=[1-9][0-9]/'
    $A shell 'dumpsys activity activities | grep topResumedActivity'
    $A logcat -c
    ;;
  end)
    OLD=$(cat "$TAGF-a11y-before.txt" 2>/dev/null); EN=$(cat "$TAGF-a11y-enabled-before.txt" 2>/dev/null)
    if [ -z "$OLD" ] || [ "$OLD" = "null" ]; then $A shell 'settings delete secure enabled_accessibility_services' >/dev/null; else $A shell "settings put secure enabled_accessibility_services '$OLD'"; fi
    [ -n "$EN" ] && [ "$EN" != "null" ] && $A shell "settings put secure accessibility_enabled $EN"
    $A uninstall lab.khome.probe | tail -1
    $A uninstall lab.khome.feeder 2>/dev/null | tail -1
    echo "== state after"; state | tee "$TAGF-home-after.txt"
    echo "== differences from before (none expected, apart from who is in front):"; diff "$TAGF-home-before.txt" "$TAGF-home-after.txt" && echo "identical"
    ;;
esac
