#!/usr/bin/env python3
"""KHome's texts, 27 languages (KIPTV's set), from i18n/ to Android resources.

    python3 scripts/i18n_build.py            # check, then write app/src/main/res/values*/strings.xml
    python3 scripts/i18n_build.py --check    # only check (exit 1 if anything is missing or stale)

Sources, never the generated strings.xml:
  i18n/strings/<lang>.json   KHome's own texts, flat {key: text}; it.json is the reference list of keys.
  i18n/borrowed.json         {KHome key: KIPTV key} — texts KIPTV already has in all its languages
                             (colours, Cancel, Close…): read from KIPTV/shared/translations at build time,
                             so the two apps always say them the same way. A key written "store:<key>" is
                             read from KIPTV's store pages instead (KIPTV/store-screenshots/src/copy): the
                             lines KIPTV presents itself with, for the "Install KIPTV" invitation.
  i18n/logos.json            {lang: name} — the name of the "Khome Loghi" add-on (logos/), the only text it
                             has (TV settings › Apps, the installer): written to logos/src/main/res/values*/.

The check is a hard gate, like KIPTV's translate.py --validate-only: every language has every key, no
empty text, the same placeholders (%1$s, %2$d…) and the same number of line breaks as the Italian, and the
app's name written "Khome" (lowercase h, the user's final choice of 29/11/2026), never "KHome".
"""
import json
import re
import sys
from pathlib import Path
from xml.sax.saxutils import escape

ROOT = Path(__file__).resolve().parent.parent
KIPTV = Path.home() / "APP/KIPTV/shared/translations"
STORE = Path.home() / "APP/KIPTV/store-screenshots/src/copy"
RES = ROOT / "app/src/main/res"
LOGOS_RES = ROOT / "logos/src/main/res"

# KIPTV's language code -> Android resource folder. en-US is the default (values/): what a TV in any
# other language gets.
LANGUAGES = {
    "en-US": "values", "en-GB": "values-en-rGB", "it": "values-it", "de": "values-de", "fr": "values-fr",
    "es-ES": "values-es", "es-419": "values-b+es+419", "pt-PT": "values-pt-rPT", "pt-BR": "values-pt-rBR",
    "nl": "values-nl", "da": "values-da", "sv": "values-sv", "nb": "values-nb", "fi": "values-fi",
    "pl": "values-pl", "ru": "values-ru", "el": "values-el", "tr": "values-tr", "sq": "values-sq",
    "ar": "values-ar", "ur": "values-ur", "hi": "values-hi", "bn": "values-bn", "ja": "values-ja",
    "ko": "values-ko", "zh-Hans": "values-b+zh+Hans", "zh-Hant": "values-b+zh+Hant",
}
PLACEHOLDER = re.compile(r"%\d+\$[sd]")
OLD_NAME = "KHome"  # the name people read is "Khome" (29/11/2026); KHome survives only in code names and paths


def flatten(node, prefix=""):
    out = {}
    for key, value in node.items():
        if isinstance(value, dict):
            out.update(flatten(value, prefix + key + "."))
        elif isinstance(value, str):
            out[prefix + key] = value
    return out


def android(text: str) -> str:
    """One text as the body of a <string>."""
    text = escape(text).replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
    if text[:1] in "@?":
        text = "\\" + text
    return text


def main() -> None:
    check_only = "--check" in sys.argv[1:]
    if [a for a in sys.argv[1:] if a != "--check"]:
        sys.exit(__doc__)
    borrowed = json.loads((ROOT / "i18n/borrowed.json").read_text())
    reference = json.loads((ROOT / "i18n/strings/it.json").read_text())
    problems, outputs = [], {}
    for lang, folder in LANGUAGES.items():
        path = ROOT / f"i18n/strings/{lang}.json"
        if not path.exists():
            problems.append(f"{lang}: i18n/strings/{lang}.json is missing")
            continue
        try:
            own = json.loads(path.read_text())
        except ValueError as error:
            problems.append(f"{lang}: not valid JSON ({error})")
            continue
        kiptv = flatten(json.loads((KIPTV / f"{lang}.json").read_text()))
        kiptv.update({"store:" + k: v for k, v in flatten(json.loads((STORE / f"{lang}.json").read_text())).items()})
        texts = {}
        for key, ref in reference.items():
            value = own.get(key)
            if not isinstance(value, str) or not value.strip():
                problems.append(f"{lang}: '{key}' is missing or empty")
                continue
            if sorted(PLACEHOLDER.findall(value)) != sorted(PLACEHOLDER.findall(ref)):
                problems.append(f"{lang}: '{key}' has different placeholders from the Italian")
            if value.count("\n") != ref.count("\n"):
                problems.append(f"{lang}: '{key}' has a different number of line breaks from the Italian")
            if OLD_NAME in value:
                problems.append(f"{lang}: '{key}' writes {OLD_NAME}: the name is Khome, lowercase h")
            texts[key] = value
        for extra in sorted(set(own) - set(reference)):
            problems.append(f"{lang}: '{extra}' is not a key of it.json")
        for key, source in borrowed.items():
            value = kiptv.get(source)
            if not value or not value.strip():
                problems.append(f"{lang}: KIPTV has no '{source}' (borrowed as '{key}')")
                continue
            texts[key] = value.strip()
        lines = ['<?xml version="1.0" encoding="utf-8"?>',
                 "<!-- GENERATED by scripts/i18n_build.py from i18n/ - do not edit. -->", "<resources>"]
        lines += [f'    <string name="{key}">{android(texts[key])}</string>' for key in sorted(texts)]
        lines.append("</resources>")
        outputs[RES / folder / "strings.xml"] = "\n".join(lines) + "\n"

    # The "Khome Loghi" add-on: one text, its name, in the same 27 languages.
    logos = json.loads((ROOT / "i18n/logos.json").read_text())
    for extra in sorted(set(logos) - set(LANGUAGES)):
        problems.append(f"i18n/logos.json: '{extra}' is not one of the 27 languages")
    for lang, folder in LANGUAGES.items():
        name = logos.get(lang)
        if not isinstance(name, str) or not name.strip():
            problems.append(f"{lang}: the add-on's name is missing or empty in i18n/logos.json")
            continue
        if OLD_NAME in name:
            problems.append(f"{lang}: the add-on's name writes {OLD_NAME}: the name is Khome, lowercase h")
        outputs[LOGOS_RES / folder / "strings.xml"] = "\n".join([
            '<?xml version="1.0" encoding="utf-8"?>',
            "<!-- GENERATED by scripts/i18n_build.py from i18n/logos.json - do not edit. -->", "<resources>",
            f'    <string name="app_name">{android(name)}</string>', "</resources>"]) + "\n"

    if problems:
        print("\n".join(problems))
        sys.exit(f"\n{len(problems)} problem(s): nothing written.")
    stale = [p for p, text in outputs.items() if not p.exists() or p.read_text() != text]
    if check_only:
        print("stale: " + ", ".join(str(p.relative_to(ROOT)) for p in stale) if stale else f"all {len(LANGUAGES)} languages complete and up to date")
        sys.exit(1 if stale else 0)
    for path in stale:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(outputs[path])
    print(f"{len(LANGUAGES)} languages complete; {len(stale)} file(s) written")


if __name__ == "__main__":
    main()
