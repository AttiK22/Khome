#!/usr/bin/env python3
"""sheet.py <cartella fotogrammi> <da> <a> <passo> <uscita.jpg> [colonne] [larghezza] — foglio di fotogrammi numerati."""
import sys, os
from PIL import Image, ImageDraw
d, a, b, step, out = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4]), sys.argv[5]
cols = int(sys.argv[6]) if len(sys.argv) > 6 else 4
w = int(sys.argv[7]) if len(sys.argv) > 7 else 480
h = w * 9 // 16
idx = list(range(a, b + 1, step))
rows = (len(idx) + cols - 1) // cols
sheet = Image.new('RGB', (cols * w, rows * h))
for n, i in enumerate(idx):
    p = os.path.join(d, 'f%04d.jpg' % i)
    if not os.path.exists(p): continue
    im = Image.open(p).convert('RGB').resize((w, h))
    ImageDraw.Draw(im).text((6, 4), str(i), fill=(255, 255, 0))
    sheet.paste(im, ((n % cols) * w, (n // cols) * h))
sheet.save(out, quality=85)
