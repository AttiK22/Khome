#!/usr/bin/env python3
"""KHome's logo, TV banner and icon — made like KIPTV's, with "Khome" where KIPTV's says "KIPTV".

    python3 scripts/make_brand_assets.py

 - the wordmark: KIPTV's K (from KIPTV's logo sources) followed by "home" in the lettering of KIPTV's
   extended logo — Outfit Black, corners slightly rounded, flat in the logo's letter colour, set tight.
   The h is lowercase, the user's final choice (29/11/2026; until then "KHome", 27/11): its stem is as
   tall as the K and the letters stand on the K's baseline, so "Khome" reads as one word.
 - the banner: the wordmark on KIPTV's black, as KIPTV's own TV banner. In mipmap-{xhdpi,xxhdpi,xxxhdpi},
   320x180 px at xhdpi and no lower densities (Play's TV banner rule; see KIPTV's tracker, 17/09/2026).
 - the icon: KIPTV's own launcher icon, copied (the K on black).
 - play/brand/khome-wordmark_Red.png: the wordmark alone, large, for store graphics.

Run it again after any change to KIPTV's logos. Nothing here is drawn by hand.
The font is scripts/fonts/Outfit[wght].ttf (SIL Open Font License, beside it): used only here, to draw
the letters; the app does not carry it.
"""
import shutil
import sys
from collections import Counter
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
KIPTV = Path.home() / "APP/KIPTV"
sys.path.insert(0, str(KIPTV / "scripts/icons"))
import brand  # noqa: E402  (KIPTV's shared helper: where the logos are and how to load them)

RES = ROOT / "app/src/main/res"
FONT = ROOT / "scripts/fonts/Outfit[wght].ttf"
WORD = "home"
TALLEST = "h"         # the letter whose top lines up with the top of the K

# Measured on KIPTV's extended logo, as fractions of the K's height.
TRACKING = -0.008      # letters set a little closer than the font's own spacing (lowercase must not touch)
GAP_AFTER_K = 0.085    # between the K and the first letter
CORNER = 0.016         # how much the letters' corners are rounded


def letter_colour() -> tuple:
    """The flat colour of KIPTV's letters: the commonest opaque colour in the right half of its logo."""
    logo = brand.load_ink(brand.extended_path("Red"))
    right = logo.crop((logo.width // 2, 0, logo.width, logo.height))
    counts = Counter(p for p in right.getdata() if p[3] == 255)
    return counts.most_common(1)[0][0]


def wordmark(height: int) -> Image.Image:
    """The K and "home", K [height] px tall, on transparent."""
    k = brand.load_ink(brand.mark_path("Red"))
    k = k.resize((round(k.width * height / k.height), height), Image.LANCZOS)

    # The font size at which the h (ascender to baseline) is as tall as the K.
    probe = ImageFont.truetype(str(FONT), 1000)
    probe.set_variation_by_axes([900])
    left, top, right, bottom = probe.getbbox(TALLEST)
    size = round(1000 * height / (bottom - top))
    font = ImageFont.truetype(str(FONT), size)
    font.set_variation_by_axes([900])
    cap_top = font.getbbox(TALLEST)[1]

    tracking = TRACKING * height
    width = round(sum(font.getlength(c) + tracking for c in WORD)) + size
    mask = Image.new("L", (width, height * 2), 0)
    draw = ImageDraw.Draw(mask)
    x = size * 0.25
    for char in WORD:
        draw.text((x, height * 0.5 - cap_top), char, font=font, fill=255)
        x += font.getlength(char) + tracking
    # Rounded corners: blur, then cut back at half — convex and concave corners both soften.
    radius = max(1.0, CORNER * height)
    mask = mask.filter(ImageFilter.GaussianBlur(radius)).point(lambda v: 255 if v >= 128 else 0)
    mask = mask.filter(ImageFilter.GaussianBlur(max(0.6, height / 400)))  # clean edge
    box = mask.point(lambda v: 255 if v > 8 else 0).getbbox()
    mask = mask.crop((box[0], round(height * 0.5), box[2], round(height * 1.5) + round(height * 0.02)))
    letters = Image.new("RGBA", mask.size, letter_colour())
    letters.putalpha(mask)

    gap = round(GAP_AFTER_K * height)
    out = Image.new("RGBA", (k.width + gap + letters.width, max(k.height, letters.height)), (0, 0, 0, 0))
    out.alpha_composite(k, (0, 0))
    out.alpha_composite(letters, (k.width + gap, 0))
    return out.crop(out.split()[3].getbbox())


def banner(width: int, height: int, mark: Image.Image) -> Image.Image:
    image = Image.new("RGBA", (width, height), brand.ANDROID_BLACK)
    # As wide on the banner as KIPTV's wordmark is on KIPTV's.
    w = round(width * 0.84)
    h = round(mark.height * w / mark.width)
    scaled = mark.resize((w, h), Image.LANCZOS)
    image.alpha_composite(scaled, ((width - w) // 2, (height - h) // 2))
    return image


def main() -> None:
    mark = wordmark(900)
    (ROOT / "play/brand").mkdir(parents=True, exist_ok=True)
    mark.save(ROOT / "play/brand/khome-wordmark_Red.png", optimize=True)
    # The same wordmark inside the app (the settings pages): 600 px wide, sharp at the 300 dp it is shown.
    inside = ROOT / "app/src/main/res/drawable-nodpi"
    inside.mkdir(parents=True, exist_ok=True)
    mark.resize((600, round(600 * mark.height / mark.width)), Image.LANCZOS).save(inside / "khome_wordmark.png", optimize=True)
    for density, (bw, bh) in [("xhdpi", (320, 180)), ("xxhdpi", (480, 270)), ("xxxhdpi", (640, 360))]:
        folder = RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        banner(bw, bh, mark).convert("RGB").save(folder / "banner.png", optimize=True)
        source = KIPTV / f"android/app-tv/src/main/res/mipmap-{density}/ic_launcher.png"
        if not source.is_file():
            sys.exit(f"KIPTV's icon is missing: {source}")
        shutil.copyfile(source, folder / "ic_launcher.png")
        print(f"mipmap-{density}: banner {bw}x{bh}, icon copied from KIPTV")
    print(f"wordmark {mark.width}x{mark.height} -> play/brand/khome-wordmark_Red.png")


if __name__ == "__main__":
    main()
