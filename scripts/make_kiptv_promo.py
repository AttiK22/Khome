#!/usr/bin/env python3
"""The pictures of the "Install KIPTV" tile, shown when KIPTV is not on the TV.

    python3 scripts/make_kiptv_promo.py

 - res/drawable-nodpi/kiptv_banner.png: KIPTV's own TV banner (copied), the tile in the dock.
 - res/drawable-nodpi/kiptv_promo.webp: the Top Shelf picture — three real screens of KIPTV on a TV
   (Home in front, Guide and Search behind), the same captures KIPTV's Play listing is made from
   (KIPTV/store-screenshots/public/captures/androidtv). One finished picture with transparency around it:
   KHome only has to draw it, on whatever page colour is set.

Run it again when KIPTV's captures or banner change.
"""
import shutil
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageEnhance, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
KIPTV = Path.home() / "APP/KIPTV"
CAPTURES = KIPTV / "store-screenshots/public/captures/androidtv"
OUT = ROOT / "app/src/main/res/drawable-nodpi"

# 550 x 209 dp of the shelf: on a 1080p screen that is this picture, pixel for pixel.
WIDTH, HEIGHT = 1100, 418
SCALE = 2  # composed larger, then reduced


def card(name: str, width: int, dim: float) -> Image.Image:
    """One capture as a rounded card with its shadow, [width] px wide (before the final reduction)."""
    source = CAPTURES / f"{name}.jpg"
    if not source.is_file():
        sys.exit(f"KIPTV's capture is missing: {source}")
    height = round(width * 9 / 16)
    shot = Image.open(source).convert("RGB").resize((width, height), Image.LANCZOS)
    if dim < 1:
        shot = ImageEnhance.Brightness(shot).enhance(dim)
    radius = round(width * 0.035)
    mask = Image.new("L", (width, height), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, width - 1, height - 1), radius, fill=255)
    pad = round(width * 0.09)
    out = Image.new("RGBA", (width + pad * 2, height + pad * 2), (0, 0, 0, 0))
    shadow = Image.new("L", out.size, 0)
    ImageDraw.Draw(shadow).rounded_rectangle((pad, pad + pad // 4, pad + width, pad + height + pad // 4), radius, fill=150)
    shadow = shadow.filter(ImageFilter.GaussianBlur(pad / 2.2))
    out.paste((0, 0, 0, 255), (0, 0), shadow)
    out.paste(shot, (pad, pad), mask)
    return out


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    w, h = WIDTH * SCALE, HEIGHT * SCALE
    canvas = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    back = round(w * 0.46)
    front = round(w * 0.58)

    def place(image: Image.Image, width: int, left: int, top: int) -> None:
        pad = round(width * 0.09)
        canvas.alpha_composite(image, (left - pad, top - pad))

    back_top = round(h * 0.30)
    place(card("search", back, dim=0.8), back, 0, back_top)
    place(card("guide", back, dim=0.8), back, w - back, back_top)
    place(card("home", front, dim=1.0), front, (w - front) // 2, round(h * 0.07))
    canvas = canvas.resize((WIDTH, HEIGHT), Image.LANCZOS)
    # The cards run off the bottom: they fade out instead of ending on a hard line above the dock.
    fade_from = round(HEIGHT * 0.76)
    ramp = Image.new("L", (1, HEIGHT), 255)
    for y in range(fade_from, HEIGHT):
        ramp.putpixel((0, y), round(255 * (1 - (y - fade_from) / (HEIGHT - fade_from)) ** 1.4))
    canvas.putalpha(ImageChops.multiply(canvas.getchannel("A"), ramp.resize(canvas.size)))
    canvas.save(OUT / "kiptv_promo.webp", "WEBP", quality=88, method=6)

    banner = KIPTV / "android/app-tv/src/main/res/mipmap-xxhdpi/tv_banner.png"
    if not banner.is_file():
        sys.exit(f"KIPTV's banner is missing: {banner}")
    shutil.copyfile(banner, OUT / "kiptv_banner.png")
    size = (OUT / "kiptv_promo.webp").stat().st_size // 1024
    print(f"kiptv_promo.webp {WIDTH}x{HEIGHT} ({size} kB), kiptv_banner.png copied")


if __name__ == "__main__":
    main()
