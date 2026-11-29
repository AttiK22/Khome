#!/usr/bin/env python3
"""soak.py [cycles] [idle-minutes] — "a night as the Home", fast-forwarded.

KHome (the release build) is the Home through its service. Each cycle is what a person does all evening:
Home key -> a few arrows -> OK (whatever is under the cursor opens) -> a moment there -> Home again.
Every so often the Home key is held (the quick panel) or pressed twice. All keys go through ONE virtual
"real" remote kept open for the whole run (the road of a physical remote: the service sees them).

Watched: does Home always bring KHome back; does the process ever die (pid); memory (PSS) at the start, on
the way and at the end; crashes and ANRs in the log; then [idle-minutes] with the Home still on screen:
frames drawn and processor time used while nothing happens (both must stay at zero).

    KH_SERIAL=emulator-5580 python3 lab/soak.py 400 10
"""
import json
import os
import random
import re
import subprocess
import sys
import time

SERIAL = os.environ.get("KH_SERIAL", "emulator-5580")
PKG = "com.kiptv.home"
HOME, UP, DOWN, LEFT, RIGHT, OK, BACK = 172, 103, 108, 105, 106, 353, 158


def adb(*args: str) -> str:
    # A device that stops answering must end the run with a clear line, not leave it waiting for ever
    # (27/11/2026: the emulator itself froze at cycle 400 and the script sat on one adb call).
    try:
        return subprocess.run(["adb", "-s", SERIAL, *args], capture_output=True, text=True, timeout=30).stdout
    except subprocess.TimeoutExpired:
        print(f"\nSTOPPED: the device no longer answers adb ({' '.join(args)[:60]})", flush=True)
        sys.exit(2)


class Remote:
    def __init__(self) -> None:
        self.proc = subprocess.Popen(["adb", "-s", SERIAL, "shell", "uinput", "-"], stdin=subprocess.PIPE, text=True)
        self.send({"id": 1, "command": "register", "name": "KH Soak Remote", "vid": 6353, "pid": 2, "bus": "usb",
                   "configuration": [{"type": 100, "data": [1]}, {"type": 101, "data": [HOME, UP, DOWN, LEFT, RIGHT, OK, BACK]}]})
        time.sleep(2.5)

    def send(self, command: dict) -> None:
        self.proc.stdin.write(json.dumps(command) + "\n")
        self.proc.stdin.flush()

    def key(self, code: int, hold: float = 0.07) -> None:
        self.send({"id": 1, "command": "inject", "events": [1, code, 1, 0, 0, 0]})
        time.sleep(hold)
        self.send({"id": 1, "command": "inject", "events": [1, code, 0, 0, 0, 0]})


def top() -> str:
    match = re.search(r"topResumedActivity=ActivityRecord\{\S+ \S+ (\S+)", adb("shell", "dumpsys", "activity", "activities"))
    return match.group(1) if match else "?"


def pid() -> str:
    return adb("shell", "pidof", PKG).strip()


def pss_mb() -> float:
    match = re.search(r"TOTAL PSS:\s+(\d+)", adb("shell", "dumpsys", "meminfo", PKG))
    return int(match.group(1)) / 1024 if match else -1.0


def cpu_ticks(process: str) -> int:
    stat = adb("shell", "cat", f"/proc/{process}/stat").split()
    return int(stat[13]) + int(stat[14]) if len(stat) > 15 else -1


def device_state() -> str:
    """The whole device, not KHome: free memory and load. Tells a tired device from a tired app."""
    info = adb("shell", "cat", "/proc/meminfo", "/proc/loadavg")
    free = re.search(r"MemAvailable:\s+(\d+)", info)
    swap = re.search(r"SwapFree:\s+(\d+)", info)
    load = info.strip().splitlines()[-1].split()[0] if info.strip() else "?"
    return f"device: {int(free.group(1)) // 1024 if free else -1} MB free, swap free {int(swap.group(1)) // 1024 if swap else -1} MB, load {load}"


def frames() -> int:
    match = re.search(r"Total frames rendered: (\d+)", adb("shell", "dumpsys", "gfxinfo", PKG))
    return int(match.group(1)) if match else -1


def main() -> None:
    cycles = int(sys.argv[1]) if len(sys.argv) > 1 else 400
    idle_minutes = float(sys.argv[2]) if len(sys.argv) > 2 else 10
    random.seed(27)
    adb("logcat", "-c")
    remote = Remote()
    remote.key(HOME)
    time.sleep(3)
    first_pid, start = pid(), time.time()
    samples = [pss_mb()]
    print(f"start: top={top()} pid={first_pid} pss={samples[0]:.1f} MB; {device_state()}", flush=True)
    home_failures, deaths, opened = 0, 0, {}
    last_pid = first_pid
    for cycle in range(1, cycles + 1):
        for _ in range(random.randint(1, 9)):
            remote.key(random.choice([RIGHT, RIGHT, RIGHT, LEFT, DOWN, DOWN, UP]))
            time.sleep(random.choice([0.08, 0.12, 0.2, 0.35]))
        time.sleep(0.5)
        remote.key(OK)
        time.sleep(random.uniform(1.2, 2.5))
        where = top().split("/")[0]
        opened[where] = opened.get(where, 0) + 1
        if cycle % 9 == 0:
            remote.key(HOME, hold=0.9)      # held: the quick panel, over the Home
            time.sleep(1.5)
            remote.key(BACK)
            time.sleep(0.6)
        elif cycle % 13 == 0:
            remote.key(HOME); time.sleep(0.25); remote.key(HOME)   # an impatient double press
        else:
            remote.key(HOME)
        time.sleep(1.3)
        if not top().startswith(PKG + "/"):
            time.sleep(1.5)
            if not top().startswith(PKG + "/"):
                home_failures += 1
                print(f"cycle {cycle}: Home did not bring KHome back (top={top()})", flush=True)
                remote.key(HOME); time.sleep(2)
        now_pid = pid()
        if now_pid != last_pid:
            deaths += 1
            print(f"cycle {cycle}: the process changed ({last_pid} -> {now_pid})", flush=True)
            last_pid = now_pid
        if cycle % 25 == 0:
            samples.append(pss_mb())
            print(f"cycle {cycle}: pss={samples[-1]:.1f} MB, {int(time.time() - start)} s; {device_state()}", flush=True)
    remote.key(HOME)
    time.sleep(5)
    log = adb("logcat", "-d")
    fatal = len(re.findall(rf"FATAL EXCEPTION[\s\S]{{0,400}}?Process: {re.escape(PKG)}\b", log))
    anr = len(re.findall(rf"ANR in {re.escape(PKG)}\b", log))
    service = adb("shell", "settings", "get", "secure", "enabled_accessibility_services").strip()
    print(f"\nused: {cycles} cycles in {int(time.time() - start)} s")
    print(f"opened: {dict(sorted(opened.items(), key=lambda kv: -kv[1])[:8])}")
    print(f"Home failed {home_failures} times; the process died {deaths} times; crashes {fatal}; ANR {anr}")
    print(f"memory: start {samples[0]:.1f} MB, highest {max(samples):.1f}, end {samples[-1]:.1f}")
    print(f"service still on: {PKG in service}")

    if idle_minutes > 0:
        process = pid()
        adb("shell", "dumpsys", "gfxinfo", PKG, "reset")
        ticks0, pss0, t0 = cpu_ticks(process), pss_mb(), time.time()
        time.sleep(idle_minutes * 60)
        ticks1, pss1 = cpu_ticks(process), pss_mb()
        print(f"\nat rest for {idle_minutes:g} min (top={top().split('/')[0]}): frames drawn {frames()}, "
              f"processor {(ticks1 - ticks0) / 100:.2f} s, memory {pss0:.1f} -> {pss1:.1f} MB, same process: {pid() == process}")


if __name__ == "__main__":
    main()
