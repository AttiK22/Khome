#!/usr/bin/env python3
"""compare.py out.png "caption|left.png|right.png" ... — rows of two screens side by side (reference | KHome), with a caption."""
import sys
from PIL import Image, ImageDraw, ImageFont

out, rows = sys.argv[1], [r.split("|") for r in sys.argv[2:]]
W, H, PAD, CAP = 960, 540, 16, 40
try:
    font = ImageFont.truetype("/System/Library/Fonts/Helvetica.ttc", 24)
except Exception:
    font = ImageFont.load_default()
sheet = Image.new("RGB", (W * 2 + PAD * 3, (H + CAP + PAD) * len(rows) + PAD), (14, 14, 16))
draw = ImageDraw.Draw(sheet)
for i, (caption, left, right) in enumerate(rows):
    y = PAD + i * (H + CAP + PAD)
    draw.text((PAD, y + 6), caption, fill=(235, 235, 240), font=font)
    for j, path in enumerate((left, right)):
        if path:
            sheet.paste(Image.open(path).convert("RGB").resize((W, H), Image.LANCZOS), (PAD + j * (W + PAD), y + CAP))
sheet.save(out)
print(out, sheet.size)
