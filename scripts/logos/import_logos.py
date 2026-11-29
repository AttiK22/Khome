#!/usr/bin/env python3
"""The official logos of the devices plugged into a TV, made ready for the "KHome Loghi" add-on.

    python3 -m venv /tmp/logos-venv && /tmp/logos-venv/bin/pip install svgelements skia-pathops
    /tmp/logos-venv/bin/python -I scripts/logos/import_logos.py --raw /tmp/logos-raw   # downloads what is missing
    python3 scripts/logos/make_logo_pack.py                                          # then the drawables

Each logo is downloaded as it is published (Simple Icons, Wikimedia Commons: see SOURCES), every shape in it is
merged into one outline (the logo in one colour, the way its owner prints it on a dark ground), and the result is
written to logos/art/<id>.svg cropped to its ink. Only those files are kept in the repo; this script is needed
again only to add or replace a logo.

The logos are their owners' trademarks. They never go into KHome itself (the app on Google Play): only into the
add-on, which is not on the Play. See logos/art/SOURCES.md and KHome's CLAUDE.md ("Loghi dei dispositivi").
"""
import argparse
import sys
import urllib.parse
import urllib.request
from pathlib import Path

from svgelements import SVG, Arc, Close, CubicBezier, Line, Move, Path as SvgPath, QuadraticBezier, Shape
import pathops

ROOT = Path(__file__).resolve().parents[2]
ART = ROOT / "logos" / "art"

SI = "https://cdn.jsdelivr.net/npm/simple-icons@{v}/icons/{slug}.svg"
COMMONS = "https://commons.wikimedia.org/wiki/Special:FilePath/{name}"
# The latest Simple Icons; 12.0.0 for the logos its later versions removed at their owners' request.
SI_NOW = "16.39.0"
SI_OLD = "12.0.0"

# id -> (where it comes from, what it is). The id is the drawable's name in the add-on (logo_<id>) and the
# brand KHome asks for (Devices.brand): change one, change both.
SOURCES = {
    "playstation": (SI.format(v=SI_NOW, slug="playstation"), "PlayStation (Sony Interactive Entertainment)"),
    "xbox": (SI.format(v=SI_OLD, slug="xbox"), "Xbox (Microsoft)"),
    "nintendoswitch": (SI.format(v=SI_OLD, slug="nintendoswitch"), "Nintendo Switch (Nintendo)"),
    "steamdeck": (SI.format(v=SI_NOW, slug="steamdeck"), "Steam Deck (Valve)"),
    "steam": (SI.format(v=SI_NOW, slug="steam"), "Steam (Valve)"),
    "appletv": (SI.format(v=SI_NOW, slug="appletv"), "Apple TV (Apple)"),
    "apple": (SI.format(v=SI_NOW, slug="apple"), "Apple (Apple)"),
    "firetv": (COMMONS.format(name=urllib.parse.quote("Amazon Fire TV 2024.svg")), "Fire TV, 2024 (Amazon)"),
    "chromecast": (SI.format(v=SI_OLD, slug="chromecast"), "Chromecast (Google)"),
    "googletv": (SI.format(v=SI_NOW, slug="googletv"), "Google TV (Google)"),
    "roku": (SI.format(v=SI_NOW, slug="roku"), "Roku (Roku)"),
    "nvidia": (SI.format(v=SI_NOW, slug="nvidia"), "NVIDIA (SHIELD)"),
    "xiaomi": (SI.format(v=SI_NOW, slug="xiaomi"), "Xiaomi (Mi Box, Mi TV Stick)"),
    "onn": (COMMONS.format(name=urllib.parse.quote("Onn 2025.svg")), "onn., 2025 (Walmart)"),
    "sky": (SI.format(v=SI_NOW, slug="sky"), "Sky (Comcast)"),
    "tim": (COMMONS.format(name=urllib.parse.quote("TIM logo (2016-present).svg")), "TIM (TIM Box, TIMVISION)"),
    "vodafone": (SI.format(v=SI_NOW, slug="vodafone"), "Vodafone"),
    "sonos": (SI.format(v=SI_NOW, slug="sonos"), "Sonos"),
    "bose": (SI.format(v=SI_NOW, slug="bose"), "Bose"),
    "denon": (SI.format(v=SI_NOW, slug="denon"), "Denon"),
    "yamaha": (SI.format(v=SI_OLD, slug="yamahacorporation"), "Yamaha"),
    "marantz": (COMMONS.format(name=urllib.parse.quote("Marantz logo.svg")), "Marantz"),
    "onkyo": (COMMONS.format(name=urllib.parse.quote("Onkyo logo.svg")), "Onkyo"),
    "samsung": (SI.format(v=SI_NOW, slug="samsung"), "Samsung"),
    "lg": (SI.format(v=SI_NOW, slug="lg"), "LG"),
    "sony": (SI.format(v=SI_NOW, slug="sony"), "Sony"),
    "panasonic": (SI.format(v=SI_NOW, slug="panasonic"), "Panasonic"),
    "philips": (COMMONS.format(name=urllib.parse.quote("Philips logo new.svg")), "Philips"),
    "bluray": (COMMONS.format(name=urllib.parse.quote("Blu-ray Disc.svg")), "Blu-ray Disc (Blu-ray Disc Association)"),
}


def fetch(url: str, dest: Path) -> None:
    if dest.exists():
        return
    request = urllib.request.Request(url, headers={"User-Agent": "logo-import/1.0"})
    with urllib.request.urlopen(request, timeout=30) as response:
        data = response.read()
    if b"<svg" not in data[:4096]:
        sys.exit(f"{url}: not an SVG")
    dest.write_bytes(data)


def to_pathops(shape: Shape) -> pathops.Path:
    """One shape of the SVG, its transforms already applied, as a pathops outline with its own fill rule."""
    out = pathops.Path()
    for seg in SvgPath(shape).segments():
        if isinstance(seg, Move):
            out.moveTo(seg.end.x, seg.end.y)
        elif isinstance(seg, Line):
            out.lineTo(seg.end.x, seg.end.y)
        elif isinstance(seg, QuadraticBezier):
            out.quadTo(seg.control.x, seg.control.y, seg.end.x, seg.end.y)
        elif isinstance(seg, CubicBezier):
            out.cubicTo(seg.control1.x, seg.control1.y, seg.control2.x, seg.control2.y, seg.end.x, seg.end.y)
        elif isinstance(seg, Arc):
            for c in seg.as_cubic_curves():
                out.cubicTo(c.control1.x, c.control1.y, c.control2.x, c.control2.y, c.end.x, c.end.y)
        elif isinstance(seg, Close):
            out.close()
    rule = (shape.values.get("fill-rule") or "nonzero").strip()
    out.fillType = pathops.FillType.EVEN_ODD if rule == "evenodd" else pathops.FillType.WINDING
    return out


def merged(svg_file: Path) -> pathops.Path:
    """Every filled shape of the logo, in one outline (its colours do not matter: the logo is shown in one)."""
    svg = SVG.parse(str(svg_file), reify=True)
    parts = []
    for element in svg.elements():
        if not isinstance(element, Shape):
            continue
        if element.fill is None or str(element.fill) in ("none", "None") or element.fill.alpha == 0:
            if element.stroke is not None and str(element.stroke) not in ("none", "None"):
                sys.exit(f"{svg_file.name}: a stroked shape — outline it first (not handled)")
            continue
        p = to_pathops(element)
        if not p.bounds or p.bounds == (0, 0, 0, 0):
            continue
        parts.append(p)
    if not parts:
        sys.exit(f"{svg_file.name}: nothing filled")
    result = pathops.Path()
    builder = pathops.OpBuilder(fix_winding=True, keep_starting_points=False)
    for p in parts:
        builder.add(p, pathops.PathOp.UNION)
    result = builder.resolve()
    result.convertConicsToQuads()
    return result


def fmt(v: float) -> str:
    s = f"{v:.3f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def svg_d(path: pathops.Path, dx: float, dy: float) -> str:
    out = []
    for verb, pts in path:
        pts = [(x - dx, y - dy) for x, y in pts]
        if verb == pathops.PathVerb.MOVE:
            out.append("M" + " ".join(f"{fmt(x)} {fmt(y)}" for x, y in pts))
        elif verb == pathops.PathVerb.LINE:
            out.append("L" + " ".join(f"{fmt(x)} {fmt(y)}" for x, y in pts))
        elif verb == pathops.PathVerb.QUAD:
            out.append("Q" + " ".join(f"{fmt(x)} {fmt(y)}" for x, y in pts))
        elif verb == pathops.PathVerb.CUBIC:
            out.append("C" + " ".join(f"{fmt(x)} {fmt(y)}" for x, y in pts))
        elif verb == pathops.PathVerb.CLOSE:
            out.append("Z")
        else:
            sys.exit(f"unexpected verb {verb}")
    return "".join(out)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--raw", required=True, type=Path, help="folder for the downloaded originals (kept out of the repo)")
    parser.add_argument("ids", nargs="*", help="only these logos (default: all)")
    args = parser.parse_args()
    args.raw.mkdir(parents=True, exist_ok=True)
    ART.mkdir(parents=True, exist_ok=True)
    wanted = args.ids or list(SOURCES)
    for logo_id in wanted:
        url, what = SOURCES[logo_id]
        raw = args.raw / f"{logo_id}.svg"
        fetch(url, raw)
        path = merged(raw)
        x0, y0, x1, y1 = path.bounds
        w, h = x1 - x0, y1 - y0
        # Normalised: the ink fills the view box, and the longest side is 1000 units (round numbers to read).
        scale = 1000.0 / max(w, h)
        path = path.transform(scale, 0, 0, scale, 0, 0)
        x0, y0, x1, y1 = path.bounds
        w, h = x1 - x0, y1 - y0
        d = svg_d(path, x0, y0)
        (ART / f"{logo_id}.svg").write_text(
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {fmt(w)} {fmt(h)}">'
            f"<!-- {what}. Trademark of its owner. From {url} -->"
            f'<path fill="#fff" d="{d}"/></svg>\n'
        )
        print(f"{logo_id:15} {fmt(w):>8} x {fmt(h):<8} {len(d):>6} chars  {what}")


if __name__ == "__main__":
    main()
