#!/bin/sh
# measure.sh <label>  — cold start x5, memory once, frames during 40 d-pad moves, for both variants.
S="${KH_SERIAL:-emulator-5560}"; A="adb -s $S"
for v in views compose; do
  P=lab.khome.perf.$v
  T=""
  for i in 1 2 3 4 5; do
    $A shell "am force-stop $P; sleep 1"
    t=$($A shell "am start -W -n $P/lab.khome.perf.MainActivity" | grep TotalTime | tr -dc 0-9)
    T="$T $t"; sleep 2
  done
  sleep 4
  PSS=$($A shell "dumpsys meminfo $P" | grep -E "TOTAL" | head -1 | awk '{print $2}')
  JAVA=$($A shell "dumpsys meminfo $P" | grep -E "Java Heap:" | awk '{print $3}')
  NAT=$($A shell "dumpsys meminfo $P" | grep -E "Native Heap:" | awk '{print $3}')
  CODE=$($A shell "dumpsys meminfo $P" | grep -E "Code:" | awk '{print $2}')
  $A shell "dumpsys gfxinfo $P reset" >/dev/null
  $A shell "for r in 1 2; do for k in 22 22 22 22 22 22 22 20 22 22 22 22 21 21 20 22 22 20 21 21 19 19 19 21 21; do input keyevent \$k; done; done"
  WORK=$($A shell "dumpsys gfxinfo $P framestats" | python3 -c "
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
print('work=%dms frames=%d over33ms=%d'%(tot,n,slow))")
  G=$($A shell "dumpsys gfxinfo $P" | grep -E "Total frames rendered|Janky frames|50th percentile|90th percentile|99th percentile" | tr '\n' ' ')
  echo "$1 $v: start(ms)=$T | PSS=${PSS}kB java=${JAVA} native=${NAT} code=${CODE} | $WORK | $G"
done
