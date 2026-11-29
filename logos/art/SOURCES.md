# Loghi del componente aggiuntivo «KHome Loghi»

Ogni logo è il **marchio del suo proprietario**. Per questo stanno solo nel componente aggiuntivo
(`com.kiptv.home.logos`), che **non va mai su Google Play**: si scarica da kiptv.app. KHome (l'app del Play) non ne
contiene nessuno e senza componente disegna il tipo di dispositivo (`Devices.Kind`).

Da dove vengono (scaricati il 29/11/2026, poi uniti in un solo contorno bianco da `scripts/logos/import_logos.py`;
l'indirizzo esatto è anche nel commento dentro ogni file):

- **Simple Icons** (raccolta CC0 dei disegni; i marchi restano dei proprietari), versione 16.39.0: playstation,
  steamdeck, steam, appletv, apple, googletv, roku, nvidia, xiaomi, sky, vodafone, sonos, bose, denon, samsung,
  lg, sony, panasonic.
- **Simple Icons 12.0.0**, per i loghi che le versioni dopo hanno tolto su richiesta dei proprietari: xbox
  (Microsoft), nintendoswitch (Nintendo), chromecast, yamaha.
- **Wikimedia Commons** (file segnati «pubblico dominio» come diritto d'autore, «marchio registrato» come
  restrizione): firetv (Amazon Fire TV 2024), onn (Onn 2025), tim (TIM logo 2016-present), marantz, onkyo,
  philips (Philips logo new), bluray (Blu-ray Disc).

Aggiungere un logo: una riga in `SOURCES` di `import_logos.py` e la stessa marca in `Devices.BRANDS`, poi
`import_logos.py <id>` e `make_logo_pack.py` (che controlla che le due liste coincidano), poi alzare
`versionCode` in `logos/build.gradle.kts`.
