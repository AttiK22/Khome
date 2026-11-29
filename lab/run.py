#!/usr/bin/env python3
"""run.py "step,step,..." — drives KHome on the emulator through ONE virtual remote and photographs it.

Steps: up down left right ok back home | long (OK held 1.2 s) | longhome | waitN (seconds, e.g. wait0.5)
       shot:name (screenshot to lab/logs/shots/n/name.png) | rec:name / stop (screen recording, 30 fps frames
       extracted to lab/logs/shots/n/name/) | focus (prints what has the focus) | start (fresh start of the dev build)
       page:name (dev build: opens a page) | x*N repeats a step.
Env: KH_SERIAL, KH_PKG (default com.kiptv.home.dev), GAP (seconds between steps, default 0.45).
"""
import json, os, subprocess, sys, time

SERIAL = os.environ.get("KH_SERIAL", "emulator-5580")
PKG = os.environ.get("KH_PKG", "com.kiptv.home.dev")
GAP = float(os.environ.get("GAP", "0.45"))
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "logs", "shots", "n")
KEYS = {"home": 172, "up": 103, "down": 108, "left": 105, "right": 106, "ok": 353, "back": 158}
os.makedirs(OUT, exist_ok=True)


def adb(*args, **kw):
    return subprocess.run(["adb", "-s", SERIAL, *args], capture_output=True, timeout=kw.get("timeout", 40))


class Remote:
    def __init__(self):
        self.proc = subprocess.Popen(["adb", "-s", SERIAL, "shell", "uinput", "-"], stdin=subprocess.PIPE, text=True)
        self.send({"id": 1, "command": "register", "name": "KH Lab Remote", "vid": 6353, "pid": 1, "bus": "usb",
                   "configuration": [{"type": 100, "data": [1]}, {"type": 101, "data": list(KEYS.values())}]})
        time.sleep(2.2)

    def send(self, command):
        self.proc.stdin.write(json.dumps(command) + "\n"); self.proc.stdin.flush()

    def key(self, code, hold=0.07):
        self.send({"id": 1, "command": "inject", "events": [1, code, 1, 0, 0, 0]})
        time.sleep(hold)
        self.send({"id": 1, "command": "inject", "events": [1, code, 0, 0, 0, 0]})


def focus():
    out = adb("logcat", "-d", "-s", "KHOME").stdout.decode(errors="replace")
    lines = [l for l in out.splitlines() if "focus " in l]
    return lines[-1].split("focus ", 1)[1] if lines else "?"


def main():
    steps = [s.strip() for s in sys.argv[1].split(",") if s.strip()]
    remote = None
    rec = None
    for raw in steps:
        name, count = raw, 1
        if "*" in raw and raw.rsplit("*", 1)[1].isdigit():
            name, count = raw.rsplit("*", 1)[0], int(raw.rsplit("*", 1)[1])
        for _ in range(count):
            if name in KEYS or name in ("long", "longhome"):
                remote = remote or Remote()
                if name == "long": remote.key(KEYS["ok"], 1.2)
                elif name == "longhome": remote.key(KEYS["home"], 1.0)
                else: remote.key(KEYS[name])
                time.sleep(GAP)
            elif name.startswith("wait"):
                time.sleep(float(name[4:] or 1))
            elif name.startswith("shot:"):
                png = adb("exec-out", "screencap", "-p").stdout
                open(os.path.join(OUT, name[5:] + ".png"), "wb").write(png)
            elif name.startswith("rec:"):
                rec = name[4:]
                adb("shell", "rm", "-f", "/sdcard/kh-rec.mp4")
                subprocess.Popen(["adb", "-s", SERIAL, "shell", "screenrecord", "--bit-rate", "12000000", "/sdcard/kh-rec.mp4"])
                time.sleep(1.2)
            elif name == "stop" and rec:
                adb("shell", "pkill", "-INT", "screenrecord"); time.sleep(1.5)
                mp4 = os.path.join(OUT, rec + ".mp4")
                adb("pull", "/sdcard/kh-rec.mp4", mp4)
                frames = os.path.join(OUT, rec); os.makedirs(frames, exist_ok=True)
                for f in os.listdir(frames): os.remove(os.path.join(frames, f))
                subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", mp4, "-vf", "fps=30,scale=960:-1", "-q:v", "4", os.path.join(frames, "f%04d.jpg")])
                print(f"rec {rec}: {len(os.listdir(frames))} frames")
                rec = None
            elif name == "focus":
                print("focus:", focus())
            elif name == "start":
                adb("logcat", "-c")
                adb("shell", f"am force-stop {PKG}; am start -n {PKG}/com.kiptv.home.HomeActivity >/dev/null")
                time.sleep(4)
            elif name.startswith("page:"):
                adb("shell", f"am start -n {PKG}/com.kiptv.home.HomeActivity --es page {name[5:]} >/dev/null")
                time.sleep(2.5)
            else:
                print("unknown step", name)
    print("focus:", focus())


main()
