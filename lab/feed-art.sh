#!/bin/sh
# feed-art.sh — lab only: gives the feeder app real-looking pictures (crops of KIPTV's demo posters) so the
# Top Shelf can be judged with photographs instead of flat colours. Then republishes its direct shelf.
S="${KH_SERIAL:-emulator-5580}"; SRC="$HOME/APP/KIPTV/store-screenshots/public/posters"; T=$(mktemp -d)
python3 - "$SRC" "$T" <<'PY'
import sys, os
from PIL import Image
src, out = sys.argv[1], sys.argv[2]
wide = ["dune-part-two-textless", "interstellar", "oppenheimer", "the-batman"]
tall = ["blade-runner-2049", "inception", "joker", "furiosa", "gladiator-ii", "john-wick-4"]
for i, name in enumerate(wide, 1):
    im = Image.open(os.path.join(src, name + ".jpg")).convert("RGB")
    w, h = im.size; ch = int(w * 9 / 16); top = int(h * 0.16)
    im.crop((0, top, w, top + ch)).resize((1280, 720), Image.LANCZOS).save(os.path.join(out, f"wideD{i}.jpg"), quality=90)
for i, name in enumerate(tall, 1):
    Image.open(os.path.join(src, name + ".jpg")).convert("RGB").resize((600, 900), Image.LANCZOS).save(os.path.join(out, f"posterD{i}.jpg"), quality=90)
PY
for f in "$T"/*.jpg; do
  n=$(basename "$f"); adb -s $S push "$f" /data/local/tmp/$n >/dev/null 2>&1
  adb -s $S shell "run-as lab.khome.feeder sh -c 'cp /data/local/tmp/$n cache/$n'; rm /data/local/tmp/$n"
done
rm -rf "$T"
adb -s $S shell "run-as lab.khome.feeder ls cache" | tr '\n' ' '; echo
