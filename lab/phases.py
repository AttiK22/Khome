#!/usr/bin/env python3
# phases.py — reads `dumpsys gfxinfo <pkg> framestats` on stdin and splits each frame's time into
# UI thread (input+animation+layout+draw recording), RenderThread (sync+issue) and GPU (swap→completed).
import sys
cols=None; rows=[]
for line in sys.stdin:
    line=line.strip()
    if line.startswith('Flags,'): cols=line.split(','); continue
    if cols and line and line[0].isdigit():
        d=dict(zip(cols,line.split(',')))
        try:
            if d['Flags']!='0': continue
            v={k:int(d[k]) for k in ('IntendedVsync','HandleInputStart','AnimationStart','PerformTraversalsStart','DrawStart','SyncQueued','SyncStart','IssueDrawCommandsStart','SwapBuffers','FrameCompleted')}
        except Exception: continue
        tot=(v['FrameCompleted']-v['IntendedVsync'])/1e6
        if tot<=0 or tot>5000: continue
        rows.append(dict(
            total=tot,
            wait=(v['HandleInputStart']-v['IntendedVsync'])/1e6,
            anim=(v['PerformTraversalsStart']-v['AnimationStart'])/1e6,
            layout=(v['DrawStart']-v['PerformTraversalsStart'])/1e6,
            record=(v['SyncQueued']-v['DrawStart'])/1e6,
            sync=(v['IssueDrawCommandsStart']-v['SyncStart'])/1e6,
            issue=(v['SwapBuffers']-v['IssueDrawCommandsStart'])/1e6,
            gpu=(v['FrameCompleted']-v['SwapBuffers'])/1e6))
if not rows: print('no frames'); sys.exit()
n=len(rows)
def med(k):
    s=sorted(r[k] for r in rows); return s[n//2]
print('frames=%d '%n + ' '.join('%s=%.1f/%.1f'%(k,sum(r[k] for r in rows)/n,med(k)) for k in rows[0]) + '   (avg/median ms)')
