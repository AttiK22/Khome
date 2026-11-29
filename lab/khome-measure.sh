#!/bin/sh
# khome-measure.sh <label> [package]  — KHome against its budget on the device in KH_SERIAL:
# cold start x5, memory at rest, frames drawn while idle (must be 0), drawing work during a fixed walk.
S="${KH_SERIAL:-emulator-5580}"; P="${2:-com.kiptv.home}"; A="adb -s $S"
echo "== $1 on $S ($P) load: $($A shell uptime | sed 's/.*load average: //')"
T=""
for i in 1 2 3 4 5; do
  $A shell "am force-stop $P; sleep 1"
  t=$($A shell "am start -W -n $P/com.kiptv.home.HomeActivity" | grep TotalTime | tr -dc 0-9)
  T="$T $t"; sleep 3
done
echo "cold start ms:$T"
sleep 6
$A shell "dumpsys meminfo $P" | grep -E "TOTAL PSS|Java Heap:|Native Heap:|Graphics:|Code:" | tr -s ' ' | tr '\n' ';'; echo
frames() { $A shell "dumpsys gfxinfo $P" | grep "Total frames rendered" | tr -dc 0-9; }
F1=$(frames); sleep 10; F2=$(frames)
echo "frames drawn in 10 s at rest: $((F2 - F1))"
$A shell "dumpsys gfxinfo $P reset" >/dev/null
$A shell "for r in 1 2; do for k in 22 22 22 22 21 21 20 22 22 20 20 21 20 22 19 19 19 19 21 21; do input keyevent \$k; done; done"
sleep 1
$A shell "dumpsys gfxinfo $P framestats" | python3 -c "
import sys
tot=0.0; n=0; slow=0; cols=None
for line in sys.stdin:
    line=line.strip()
    if line.startswith('Flags,'): cols=line.split(','); continue
    if cols and line and line[0].isdigit():
        v=line.split(',')
        try:
            d=dict(zip(cols,v))
            if d['Flags']!='0': continue
            ms=(int(d['FrameCompleted'])-int(d['IntendedVsync']))/1e6
            if ms<=0 or ms>5000: continue
            tot+=ms; n+=1; slow+= ms>33
        except Exception: pass
print('walk of 40 moves: work=%dms frames=%d over33ms=%d avg=%.1fms'%(tot,n,slow,tot/max(n,1)))"
$A shell "dumpsys gfxinfo $P" | grep -E "Janky frames:|50th percentile|90th percentile|99th percentile|50th gpu|90th gpu" | tr '\n' ' '; echo
