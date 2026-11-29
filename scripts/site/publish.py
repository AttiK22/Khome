#!/usr/bin/env python3
"""Pubblica l'APK di Khome sul sito (kiptv.app/khome/download): R2 + link + manifest dell'autoaggiornamento.

La pagina di Khome sta su akode.dev (~/APP/akode-website/khome) dal 2026-11-29: questo script non la tocca.

L'APK del sito è la build `site` di app/build.gradle.kts: i loghi ufficiali dei dispositivi dentro, il proprio
aggiornamento automatico, firmato con la chiave di caricamento di KIPTV (la stessa degli APK di KIPTV fuori dal
Play). Non va MAI su Google Play (CLAUDE.md, «Loghi dei dispositivi»).

Stesso schema di KIPTV `scripts/fire/publish.py`: la prova a vuoto (default) controlla tutto senza scrivere nulla;
caricamento e push del sito partono solo con `--publish`, dopo una conferma.

    python3 scripts/site/publish.py                      # prova a vuoto: build, verifica, cosa cambierebbe
    python3 scripts/site/publish.py --publish            # carica su R2 e aggiorna il sito (chiede conferma)
    python3 scripts/site/publish.py --publish --skip-build
    python3 scripts/site/publish.py --allow-dirty        # prova di sviluppo con modifiche non committate

Passi:
  1. versione = khomeVersionName / khomeVersionCode in app/build.gradle.kts; il versionCode deve superare quello
     di khome/latest.json sul sito (alla prima uscita non c'è).
  2. `:app:assembleSite` (mai con le proprietà di prova -Pkhome.*) e verifica dell'APK: pacchetto e versione,
     firma = chiave di caricamento di KIPTV, permesso e receiver dell'aggiornamento, niente http in chiaro,
     indirizzo vero del manifest, i loghi dentro.
  3. copia in release-artifacts/Khome-<v>-<code>.apk, sha256/md5.
  4. upload su R2 (bucket di KIPTV, servito da dl.kiptv.app) con NOME NUOVO: l'oggetto non deve esistere
     (cache Cloudflare di 4 ore: sovrascrivere servirebbe il file vecchio). Verifica etag == md5.
  5. sito (repo kiptv-website): `/khome/download` in `_redirects` (la prima volta aggiunge il blocco),
     `khome/latest.json` riscritto; diff, 🛑 conferma, commit + push (= pubblicazione su Cloudflare Pages).
  6. attende che il manifest e il link rispondano con la versione nuova.

Il codice Downloader di Khome (aftvnews.com) punta a https://kiptv.app/khome/download.
Credenziali R2: ~/.kiptv-secrets/r2.env, come KIPTV.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
GRADLE = ROOT / "app" / "build.gradle.kts"
BUILD_OUTPUT = ROOT / "app" / "build" / "outputs" / "apk" / "site" / "app-site.apk"
ARTIFACTS = ROOT / "release-artifacts"
WEBSITE = Path(os.environ.get("KIPTV_WEBSITE", Path.home() / "APP" / "kiptv-website"))
AKODE_WEBSITE = Path(os.environ.get("AKODE_WEBSITE", Path.home() / "APP" / "akode-website"))
SECRETS = Path(os.path.expanduser(os.environ.get("KIPTV_R2_ENV", "~/.kiptv-secrets/r2.env")))
SDK = Path(os.path.expanduser("~/Library/Android/sdk"))

PACKAGE = "com.kiptv.home"
DL_HOST = "https://dl.kiptv.app"
SITE = "https://kiptv.app"
MANIFEST_PATH = "khome/latest.json"
PUBLIC_PATH = "/khome/download"
MANIFEST_URL = f"{SITE}/{MANIFEST_PATH}"
UA = "khome-site-publish/1.0"
# KIPTV's upload key (~/.kiptv-secrets/kiptv-release.jks), the same as KIPTV's scripts/fire/publish.py.
OUR_CERT_SHA256 = "9261f05143427d09076a6e417f04c5c6e04ea91286e5d3b11cd3e5614859ed00"
RECEIVERS = ("com.kiptv.home.update.UpdateInstallReceiver", "com.kiptv.home.update.UpdateReplacedReceiver")
REDIRECT_BLOCK = """
# Khome (launcher per Android TV) fuori dal Play: l'APK del sito, coi loghi ufficiali dei dispositivi dentro.
# Stesso schema di /fire: un nome per versione, il redirect si sposta a ogni build, mai sovrascrivere l'oggetto
# su R2. L'app legge khome/latest.json per aggiornarsi. Lo aggiorna ~/APP/KHome/scripts/site/publish.py.
/khome/download  {url}  302
"""


def die(msg: str) -> None:
    print(f"✗ {msg}", file=sys.stderr)
    sys.exit(1)


def ok(msg: str) -> None:
    print(f"✓ {msg}")


def run(cmd: list[str], cwd: Path | None = None, env: dict | None = None, capture: bool = False) -> str:
    r = subprocess.run(cmd, cwd=cwd, env=env, text=True, capture_output=capture)
    if r.returncode != 0:
        die(f"{' '.join(cmd[:3])}…: uscito con {r.returncode}" + (f"\n{r.stderr}" if capture else ""))
    return r.stdout if capture else ""


def gradle_version() -> tuple[str, int]:
    text = GRADLE.read_text()
    name = re.search(r'^val khomeVersionName = "([^"]+)"', text, re.M)
    code = re.search(r"^val khomeVersionCode = (\d+)", text, re.M)
    if not name or not code:
        die("app/build.gradle.kts: non trovo khomeVersionName / khomeVersionCode")
    return name.group(1), int(code.group(1))


def published_manifest() -> dict | None:
    path = WEBSITE / MANIFEST_PATH
    if not path.exists():
        return None
    return json.loads(path.read_text())


def git_clean(repo: Path, paths: tuple[str, ...] = ()) -> bool:
    out = subprocess.run(["git", "status", "--porcelain", "--untracked-files=no", "--", *paths],
                         cwd=repo, text=True, capture_output=True).stdout.strip()
    return not out


def tool(name: str) -> Path:
    tools = sorted((SDK / "build-tools").iterdir(), key=lambda p: [int(x) if x.isdigit() else 0 for x in re.split(r"[.-]", p.name)])
    path = tools[-1] / name
    if not path.exists():
        die(f"manca {path}")
    return path


def verify(apk: Path, name: str, code: int) -> None:
    badging = run([str(tool("aapt2")), "dump", "badging", str(apk)], capture=True)
    m = re.search(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'", badging)
    if not m or m.group(1) != PACKAGE or int(m.group(2)) != code or m.group(3) != name:
        die(f"{apk.name}: atteso {PACKAGE} {name} ({code}), trovato {m.groups() if m else '?'}")
    ok(f"{PACKAGE} {name} ({code})")
    if "android.permission.REQUEST_INSTALL_PACKAGES" not in badging:
        die("manca il permesso REQUEST_INSTALL_PACKAGES: niente aggiornamento automatico")
    certs = run([str(tool("apksigner")), "verify", "--print-certs", str(apk)], capture=True)
    digests = set(re.findall(r"certificate SHA-256 digest: ([0-9a-f]{64})", certs))
    if digests != {OUR_CERT_SHA256}:
        die(f"firmato con {sorted(digests)}, attesa la chiave di caricamento di KIPTV {OUR_CERT_SHA256[:12]}…")
    ok("firma = chiave di caricamento di KIPTV")
    manifest = run([str(tool("aapt2")), "dump", "xmltree", "--file", "AndroidManifest.xml", str(apk)], capture=True)
    for receiver in RECEIVERS:
        if receiver not in manifest:
            die(f"manca {receiver} nel manifest")
    # Play Protect blocks a downloaded APK that declares either of these (Philips, 29/11/2026): never in the site APK.
    for blocked in ("BIND_ACCESSIBILITY_SERVICE", "BIND_NOTIFICATION_LISTENER_SERVICE", "HomeKeyService", "KHomeNotifications"):
        if blocked in manifest:
            die(f"il manifest contiene {blocked}: Play Protect bloccherebbe l'installazione da Downloader")
    ok("niente servizio di accessibilità né lettura delle notifiche (Play Protect)")
    if re.search(r"usesCleartextTraffic\([^)]*\)=true", manifest):
        die("http in chiaro acceso: è una build di prova (-Pkhome.updateTest), non si pubblica")
    ok("aggiornamento automatico dichiarato, niente http in chiaro")
    resources = run([str(tool("aapt2")), "dump", "resources", str(apk)], capture=True)
    logos = len(re.findall(r"drawable/logo_\w+", resources))
    if logos == 0:
        die("nessun logo dentro: la build site li deve avere (logos/drawables)")
    ok(f"loghi dei dispositivi dentro: {logos}")
    dex = subprocess.run(["unzip", "-p", str(apk), "classes*.dex"], capture_output=True).stdout
    if MANIFEST_URL.encode() not in dex or b"10.0.2.2" in dex:
        die(f"l'APK non legge {MANIFEST_URL} (build di prova?)")
    ok(f"legge gli aggiornamenti da {MANIFEST_URL}")


def build(skip: bool, name: str, code: int) -> Path:
    target = ARTIFACTS / f"Khome-{name}-{code}.apk"
    if skip:
        if not target.exists():
            die(f"--skip-build ma manca {target}")
        return target
    print("… :app:assembleSite")
    run([str(ROOT / "gradlew"), ":app:assembleSite", "--console=plain", "-q"], cwd=ROOT)
    ARTIFACTS.mkdir(exist_ok=True)
    shutil.copyfile(BUILD_OUTPUT, target)
    return target


def digests(apk: Path) -> tuple[str, str]:
    sha, md5 = hashlib.sha256(), hashlib.md5()
    with apk.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            sha.update(chunk)
            md5.update(chunk)
    return sha.hexdigest(), md5.hexdigest()


def r2_env() -> dict:
    if not SECRETS.exists():
        die(f"manca {SECRETS}")
    vals = {}
    for line in SECRETS.read_text().splitlines():
        line = line.strip()
        if line and not line.startswith("#") and "=" in line:
            k, v = line.split("=", 1)
            vals[k.strip()] = v.strip().strip('"').strip("'")
    for k in ("R2_ACCOUNT_ID", "R2_ACCESS_KEY_ID", "R2_SECRET_ACCESS_KEY"):
        if not vals.get(k):
            die(f"{SECRETS}: manca {k}")
    if not shutil.which("rclone"):
        die("rclone non installato (brew install rclone)")
    env = dict(
        os.environ,
        RCLONE_CONFIG_R2_TYPE="s3",
        RCLONE_CONFIG_R2_PROVIDER="Cloudflare",
        RCLONE_CONFIG_R2_ACCESS_KEY_ID=vals["R2_ACCESS_KEY_ID"],
        RCLONE_CONFIG_R2_SECRET_ACCESS_KEY=vals["R2_SECRET_ACCESS_KEY"],
        RCLONE_CONFIG_R2_ENDPOINT=f"https://{vals['R2_ACCOUNT_ID']}.r2.cloudflarestorage.com",
        RCLONE_CONFIG_R2_ACL="private",
    )
    env["_BUCKET"] = vals.get("R2_BUCKET", "kiptv-downloads")
    run(["rclone", "lsjson", "--max-depth", "1", f"r2:{env['_BUCKET']}"], env=env, capture=True)
    ok(f"R2 {env['_BUCKET']} raggiungibile")
    return env


def head(url: str) -> dict:
    req = urllib.request.Request(url, method="HEAD", headers={"Cache-Control": "no-cache", "User-Agent": UA})
    try:
        with urllib.request.urlopen(req, timeout=20) as r:
            return {k.lower(): v for k, v in r.headers.items()} | {"status": r.status}
    except urllib.error.HTTPError as e:
        return {"status": e.code}


def upload(apk: Path, md5: str, env: dict | None, publish: bool) -> str:
    url = f"{DL_HOST}/{apk.name}"
    h = head(url)
    if h.get("status") == 200:
        if (h.get("etag") or "").strip('"') == md5:
            ok(f"{url} già caricato (etag == md5): riuso")
            return url
        die(f"{url} esiste già con un contenuto diverso: mai sovrascrivere. Alza khomeVersionCode.")
    if not publish:
        ok(f"{url} libero (prova a vuoto: non carico)")
        return url
    run(["rclone", "copyto", "--s3-no-check-bucket", "--progress", str(apk), f"r2:{env['_BUCKET']}/{apk.name}"], env=env)
    for _ in range(25):  # appena caricato, Cloudflare può rispondere 404 per un paio di minuti
        h = head(url)
        if h.get("status") == 200:
            break
        time.sleep(10)
    else:
        die(f"dopo l'upload {url} risponde ancora {h.get('status')}")
    if (h.get("etag") or "").strip('"') != md5 or int(h.get("content-length", 0)) != apk.stat().st_size:
        die("etag o dimensione diversi dal file locale: controlla su R2")
    ok(f"caricato, etag == md5 ({md5})")
    return url


def redirects_text(text: str, url: str) -> str:
    pat = re.compile(rf"^({re.escape(PUBLIC_PATH)}\s+)https://\S+(\s+302)$", re.M)
    if pat.search(text):
        return pat.sub(rf"\g<1>{url}\g<2>", text)
    return text.rstrip("\n") + "\n" + REDIRECT_BLOCK.format(url=url)


def manifest_json(name: str, code: int, url: str, sha256: str, size: int) -> str:
    return json.dumps({
        "versionCode": code,
        "versionName": name,
        "url": url,
        "sha256": sha256,
        "size": size,
        "minSdk": 26,
        "publishedAt": time.strftime("%Y-%m-%d"),
    }, indent=2) + "\n"


def main() -> None:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--publish", action="store_true", help="carica su R2 e aggiorna il sito (default: prova a vuoto)")
    ap.add_argument("--skip-build", action="store_true", help="riusa release-artifacts/Khome-<v>-<code>.apk")
    ap.add_argument("--allow-dirty", action="store_true", help="prova con modifiche non committate (mai con --publish)")
    ap.add_argument("--yes", action="store_true", help="non chiedere conferma prima del push del sito")
    args = ap.parse_args()
    if args.publish and args.allow_dirty:
        die("--allow-dirty è solo per le prove: si pubblica solo ciò che è committato")

    name, code = gradle_version()
    published = published_manifest()
    print(f"Khome {name} ({code})" + (f" · sul sito c'è {published['versionName']} ({published['versionCode']})" if published else " · prima uscita"))
    if published and code <= int(published["versionCode"]):
        die(f"khomeVersionCode {code} non supera quello pubblicato ({published['versionCode']}): alzalo")
    if not args.allow_dirty and not git_clean(ROOT):
        die("Khome ha modifiche non committate: si pubblica solo ciò che è committato")
    if not (WEBSITE / "_redirects").exists():
        die(f"non trovo il sito in {WEBSITE}")
    site_files = ("_redirects", MANIFEST_PATH)
    if not git_clean(WEBSITE, ("_redirects",)):
        die("kiptv-website: _redirects ha modifiche non committate")
    # La pagina di Khome sta su akode.dev dal 2026-11-29; su kiptv.app restano solo download e manifest.
    if not (AKODE_WEBSITE / "khome" / "index.html").exists():
        if args.publish:
            die("akode-website: manca la pagina khome/index.html (va pubblicata prima dell'APK)")
        print("! akode-website: manca ancora la pagina khome/index.html (serve prima di --publish)")

    env = r2_env() if args.publish else None
    apk = build(args.skip_build, name, code)
    verify(apk, name, code)
    sha256, md5 = digests(apk)
    size = apk.stat().st_size
    ok(f"{apk.name}: {size / 1e6:.1f} MB, sha256 {sha256[:12]}…")
    url = upload(apk, md5, env, args.publish)

    redirects = WEBSITE / "_redirects"
    new_redirects = redirects_text(redirects.read_text(), url)
    new_manifest = manifest_json(name, code, url, sha256, size)
    if not args.publish:
        print(f"\nProva a vuoto riuscita. Con --publish:\n  _redirects: {PUBLIC_PATH} → {url}\n  {MANIFEST_PATH}: versionCode {code}")
        return

    redirects.write_text(new_redirects)
    (WEBSITE / MANIFEST_PATH).write_text(new_manifest)
    run(["git", "add", "-N", "--", *site_files], cwd=WEBSITE)
    subprocess.run(["git", "--no-pager", "diff", "--", *site_files], cwd=WEBSITE)
    if not args.yes and not (sys.stdin.isatty() and input("Pubblico il sito con queste modifiche? [y/N] ").strip().lower() == "y"):
        subprocess.run(["git", "checkout", "--", "_redirects"], cwd=WEBSITE)
        subprocess.run(["git", "reset", "-q", "--", MANIFEST_PATH], cwd=WEBSITE)
        if subprocess.run(["git", "cat-file", "-e", f"HEAD:{MANIFEST_PATH}"], cwd=WEBSITE).returncode == 0:
            subprocess.run(["git", "checkout", "--", MANIFEST_PATH], cwd=WEBSITE)
        else:
            (WEBSITE / MANIFEST_PATH).unlink()
        die("annullato: sito rimesso com'era (l'APK su R2 resta, non è collegato a nulla)")
    run(["git", "add", "--", *site_files], cwd=WEBSITE)
    run(["git", "commit", "-q", "-m", f"release(khome): {name} ({code})\n\nCo-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"], cwd=WEBSITE)
    run(["git", "push", "origin", "main"], cwd=WEBSITE)
    ok("sito: commit e push fatti, attendo Cloudflare Pages…")

    for _ in range(40):
        time.sleep(15)
        try:
            req = urllib.request.Request(MANIFEST_URL, headers={"Cache-Control": "no-cache", "User-Agent": UA})
            with urllib.request.urlopen(req, timeout=20) as r:
                if json.load(r).get("versionCode") == code:
                    break
        except Exception:
            pass
    else:
        die(f"dopo 10 minuti {MANIFEST_URL} non riporta ancora {code}")
    ok(f"{MANIFEST_URL} pubblicato")
    req = urllib.request.Request(f"{SITE}{PUBLIC_PATH}", method="HEAD", headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=30) as r:
        if r.url != url:
            die(f"{SITE}{PUBLIC_PATH} finisce su {r.url}, atteso {url}")
    ok(f"{SITE}{PUBLIC_PATH} → {url}")


if __name__ == "__main__":
    main()
