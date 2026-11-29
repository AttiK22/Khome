#!/usr/bin/env python3
"""Copies KIPTV's design files into KHome (icons, the K loader, the twelve themes).

    python3 scripts/copy_kiptv_design.py            # copy
    python3 scripts/copy_kiptv_design.py --check    # say whether the copies are stale (exit 1 if so)

The copies keep KIPTV's package (com.kiptv.designsystem.*) and are never edited by hand: change
KIPTV (or its generators in KIPTV/scripts/icons/), then run this again. The only rewrites are the
ones listed in REWRITES, each needed because KHome carries no Material library; the script stops
if a copied file still imports Material, so a new dependency in KIPTV is noticed here, not on a TV.
"""
import sys
from pathlib import Path

KIPTV = Path.home() / "APP/KIPTV/android/designsystem/src/main/java/com/kiptv/designsystem"
DEST = Path(__file__).resolve().parent.parent / "app/src/main/java/com/kiptv/designsystem"

FILES = [
    "icon/KipGlyph.kt",
    "icon/KipGlyphs.kt",
    "component/KipLoader.kt",
    "component/KipLoaderGeometry.kt",
    "theme/KIPThemeColor.kt",
]

# (file, old, new)
REWRITES = [
    ("icon/KipGlyph.kt", "import androidx.compose.material3.LocalContentColor", "import com.kiptv.home.design.LocalContentColor"),
]

# KIPThemeColor.kt also holds KIPTV's ambient-background state, which KHome does not have.
CUT_FROM = {"theme/KIPThemeColor.kt": "/**\n * Global, Compose-observable holder for the ambient background colour"}

# KipGlyphs.kt holds every icon of KIPTV (sixty-odd), all built the first time any one is touched.
# KHome uses a handful: only these are copied, so the Home starts without drawing the rest.
# An icon wanted here later: add its name and run the script.
KEEP_GLYPHS = ["Home", "Settings", "Theme", "Display", "Info", "Switch", "Delete", "Show", "Hide", "Play", "Reminders", "Downloads"]

HEADER = "// COPY of KIPTV designsystem/{name} — do not edit: run scripts/copy_kiptv_design.py\n"


def only_kept_glyphs(text: str) -> str:
    """Keeps the file's head and the `val X = KipGlyph(...)` blocks named in KEEP_GLYPHS."""
    marker = "    val "
    head, _, body = text.partition("object KipGlyphs {\n")
    blocks, current = [], None
    for line in body.splitlines(keepends=True):
        if line.startswith(marker) and "= KipGlyph(" in line:
            current = [line]
            blocks.append(current)
        elif current is not None:
            current.append(line)
    kept, found = [], set()
    for block in blocks:
        name = block[0][len(marker):].split(" ", 1)[0]
        if name in KEEP_GLYPHS:
            found.add(name)
            # A block runs up to the next one: drop what trails after its closing parenthesis.
            text_block = "".join(block)
            end = text_block.rfind("\n    )\n")
            kept.append(text_block[: end + len("\n    )\n")])
    missing = [n for n in KEEP_GLYPHS if n not in found]
    if missing:
        sys.exit(f"icon/KipGlyphs.kt: KIPTV has no icon named {', '.join(missing)} — fix KEEP_GLYPHS")
    return head + "object KipGlyphs {\n" + "\n".join(kept) + "}\n"


def build(name: str) -> str:
    text = (KIPTV / name).read_text()
    if name in CUT_FROM:
        at = text.find(CUT_FROM[name])
        if at < 0:
            sys.exit(f"{name}: the part to leave out was not found — KIPTV changed, update CUT_FROM")
        text = text[:at].rstrip() + "\n"
    for file, old, new in REWRITES:
        if file == name:
            if old not in text:
                sys.exit(f"{name}: '{old}' not found — KIPTV changed, update REWRITES")
            text = text.replace(old, new)
    if name == "icon/KipGlyphs.kt":
        text = only_kept_glyphs(text)
    if "androidx.compose.material" in text:
        bad = [l for l in text.splitlines() if "androidx.compose.material" in l]
        sys.exit(f"{name}: still needs Material ({bad[0].strip()}): add a rewrite or leave the file out")
    return HEADER.format(name=name) + text


def main() -> None:
    check = "--check" in sys.argv[1:]
    unknown = [a for a in sys.argv[1:] if a != "--check"]
    if unknown:
        sys.exit(__doc__)
    stale = []
    for name in FILES:
        wanted = build(name)
        target = DEST / name
        if target.exists() and target.read_text() == wanted:
            continue
        stale.append(name)
        if not check:
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(wanted)
    if check:
        print("stale: " + ", ".join(stale) if stale else "the copies are up to date")
        sys.exit(1 if stale else 0)
    print("copied: " + ", ".join(stale) if stale else "nothing to copy, already up to date")


if __name__ == "__main__":
    main()
