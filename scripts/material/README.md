# Icone di Google (Material Symbols) per il tema Carta

Le tessere di sistema del tema **Carta** (Impostazioni, TV, lettore, foto, aiuto, browser, file) usano le icone
che Google usa su Google TV: **Material Symbols**, stile *Outlined*, 24 px, così come Google le pubblica in
https://github.com/google/material-design-icons (`symbols/web/<nome>/materialsymbolsoutlined/<nome>_24px.svg`).

- Licenza: **Apache 2.0** (`LICENSE`, copiata anche dentro l'app in `assets/licenses/material-symbols.txt`).
  Si possono usare anche in un'app commerciale; i file non vanno ritoccati.
- In `symbols/` gli SVG come scaricati. Per aggiungerne uno: scaricarlo con lo stesso percorso, aggiungerlo a
  `GLYPHS` in `scripts/make_material_glyphs.py` e rilanciare lo script (scrive `design/MaterialGlyphs.kt`).
- Nel tema **Vetro** le stesse tessere usano le icone di KIPTV/Khome (`KipGlyphs`, `KhGlyphs`), mai quelle di
  Apple: i disegni di Apple non si possono copiare.
