# Khome — guida per Claude

Khome è una Home (launcher) per Android TV e Google TV ispirata ad Apple TV: dock di app in primo
piano, sopra un Top Shelf con i contenuti dell'app a fuoco, sotto tutte le altre app. Sostituisce la
Home di sistema. App nuova, scritta da zero (nessun fork: Projectivy, FLauncher e simili sono solo
spunto), separata da KIPTV ma con la sua identità. Fire TV fuori dalla v1.

**Stato vivo e tappe: `KHOME-PLAN.md`.** Leggerlo PRIMA di lavorare e aggiornarlo appena una voce
cambia stato, con la data. Le prove della fase zero e i loro risultati stanno lì (sezione 1): non
rifarle, non contraddirle senza una prova nuova.

## Con chi lavori

- L'utente non è tecnico: rispondere **in italiano, con parole semplici**, prima la risposta.
- **Le scelte tecniche le fai tu e le provi tu** (emulatore, TV vere quando sono accese). All'utente si
  chiedono solo le scelte di prodotto (elenco aperto: sezione 9 del piano).
- Commit solo quando funziona e solo se chiesto. Niente build o emulatori pesanti in parallelo sul Mac.

## Priorità, in ordine (decidono ogni dubbio)

1. **Veloce e leggera** anche su TV da 1-2 GB. La Home è sempre in memoria.
2. **Completa** come una Home di sistema.
3. **Curata** nei dettagli (fuoco, animazioni).

## Regole che non si discutono

### Prestazioni
- **Zero lavoro in background**: niente servizi in più, WorkManager, sveglie, rete di iniziativa
  propria. Khome lavora solo quando è a schermo.
- **La scheda grafica è il limite, non la memoria** (lezione di KIPTV sulle TV vere): niente sfocature
  dal vivo, niente grandi strati trasparenti, sfondo = un'immagine sola già pronta, **zero fotogrammi a
  riposo** (nessuna animazione che gira da ferma, nemmeno un "respiro" del fuoco), ogni punto disegnato
  al massimo ~2 volte, 1080p anche sui pannelli 4K.
- **Niente sfumature calcolate dal vivo sulle superfici grandi** (misurato sulla Philips il 28/11/2026: la
  scheda grafica passava da 5 a 16 ms a fotogramma col terzo aspetto, ed erano proprio queste): il vetro della
  dock e del pannello delle cartelle è un'immagine preparata una volta (`GlassPlate`, a tre pezzi); angoli
  arrotondati e bordino delle tessere stanno dentro l'immagine dell'app (`BannerStore.Plate`, niente ritaglio
  a ogni fotogramma); lo sfondo cambia tinta solo quando il cursore si ferma (`PAGE_SETTLE_MS`). Prima di
  aggiungere un effetto, misurarlo con la versione `lab` (sotto, Laboratorio).
- Budget sulla Philips (1,7 GB): memoria a riposo ≤ 60 MB, Home → visibile ≤ 0,3 s, avvio a freddo
  ≤ 1,5 s. Si misura il **lavoro totale** di disegno, non la percentuale di fotogrammi lenti (mente).
- Niente librerie pesanti: Compose **solo fondamenta** (`ui` + `foundation`), niente Material, niente
  `tv-material`, niente Hilt, Room, WorkManager. Ogni dipendenza nuova va giustificata contro il budget.

### Diventare la Home (provato il 27/11/2026, dettagli nel piano § 1a e § 4)
- La scelta di sistema ("Home predefinita") **non basta** dove c'è la Home di Google (si è data la
  precedenza): si chiede lo stesso, poi si controlla se il tasto Home arriva davvero a noi.
- Strada normale = **servizio di accessibilità** sul tasto Home + "rimettiti davanti" quando compare la
  Home di sistema. La Home di sistema resta installata e accesa: è la via di ritorno.
- Il servizio fa solo quello. `canRetrieveWindowContent=false`, eventi solo dai pacchetti della Home di
  sistema, mai `isAccessibilityTool`. Prima di accenderlo: spiegazione chiara dentro l'app e consenso
  (regole Play). Ogni cambiamento a cosa fa il servizio = nuova dichiarazione su Play Console.
- **Mai** chiedere a un cliente normale di spegnere la Home di sistema (strada ADB): se poi Khome viene
  disinstallata resta lo schermo nero e si esce solo con ADB. La strada ADB sta in una pagina per
  esperti, con l'avviso e il comando di ritorno.
- "Torna alla Home originale" deve funzionare sempre, da Impostazioni di Khome, in un passo.

### KIPTV
- KIPTV è la prima app della dock di default. Il suo Top Shelf apre direttamente il contenuto con i
  link `kiptv://play/…` / `kiptv://detail/…` che KIPTV già pubblica
  (`~/APP/KIPTV/android/app-tv/src/main/java/com/kiptv/tv/homescreen/`).
- **Playlist bloccata col PIN = fuori dall'app resta vuoto.** Khome non mostra e non tiene su disco
  nulla di una playlist bloccata; il PIN lo chiede KIPTV, mai Khome. Regole in
  `~/APP/KIPTV/KIPTV-PLAYLIST-PIN-LOCK-PLAN.md`.
- Canale diretto (piano § 5): KIPTV spinge, Khome non sveglia mai KIPTV; ognuna controlla l'impronta
  della firma dell'altra contro l'elenco delle nostre due chiavi (Play e APK hanno firme diverse).
- Quello che tocca il codice di KIPTV segue le regole di `~/APP/KIPTV/CLAUDE.md` (6 app, release,
  ecc.) e si fa nel suo repository.

### Identità (riprese da KIPTV, vedi il suo CLAUDE.md)
- Font dalla centralina (`design/Theme.kt`: `KhFontFamily`, `KhType`, testo sempre con `KhText`), 12 temi
  (`KipThemeState`), K di caricamento "Giro" (`KipLoader`), icone KipGlyphs, LIVE sempre rosso #AD0009, solo
  tema scuro. Fuoco = l'elemento cresce o diventa bianco pieno: **niente cornici, niente aloni, niente
  animazioni che continuano da ferme**. Forme e disposizione invece sono di Apple TV: vedi "Aspetto" sotto.
- I file di KIPTV si copiano con `python3 scripts/copy_kiptv_design.py` (pacchetto `com.kiptv.designsystem`,
  intestazione "COPY"): mai ritoccarli a mano. Delle icone si copiano solo quelle in `KEEP_GLYPHS`. Le icone
  che servono solo a Khome (rete, ingressi, recenti) stanno in `design/KhGlyphs.kt`, stesso formato.
- Icona e banner: `python3 scripts/make_brand_assets.py`. **Marchio deciso dall'utente (27/11/2026)**: icona =
  quella di KIPTV (copiata), banner = la scritta nello stile del logo KIPTV: la K rossa del logo + le lettere in
  Outfit Black (`scripts/fonts/`, licenza OFL accanto), stesso colore piatto delle lettere di KIPTV.
  **Dal 29/11/2026 la scritta è "Khome", con la h minuscola** (scelta definitiva dell'utente; prima K e H
  maiuscole): l'asta della h è alta quanto la K e le lettere poggiano sulla sua stessa linea. Non ridisegnarlo a
  mano: si cambia lo script. Il logo vecchio è in `~/KIPTV-lab/khome-notes/snap-1129-1517-logo-KHome-prima.tgz`.
- **Il nome si scrive "Khome", h minuscola, ovunque lo legga una persona** (testi delle 27 lingue, nome
  dell'app, componente «Khome Loghi», schede e dichiarazioni per Google Play, note): scelta definitiva
  dell'utente del 29/11/2026. `scripts/i18n_build.py` blocca un testo con la grafia con l'H maiuscola. Restano
  con la H maiuscola solo i nomi interni, che nessuno vede e che non si toccano: classi (`KHomeApp`,
  `KHomeDream`, `KHomeNotifications`: il salvaschermo e i servizi già scelti sulle TV sono legati a quei nomi),
  tema `Theme.KHome`, cartella `~/APP/KHome`, emulatore `KHome_ATV`, commenti nel codice.
- Scheda "Installa KIPTV" (quando KIPTV non c'è): `python3 scripts/make_kiptv_promo.py` copia il banner di KIPTV
  e compone la grafica del Top Shelf dalle catture vere di KIPTV (`store-screenshots/public/captures/androidtv`);
  un'immagine sola già pronta, niente composizione dal vivo. Le frasi sono quelle della scheda di KIPTV sugli
  store (`i18n/borrowed.json`, chiavi `store:…`). "KIPTV c'è?" = il sistema, per nome dell'app (`Installed.kiptv`):
  vale per Play e per l'APK, **mai** dedurlo dall'elenco delle tessere.
- **Nessun testo scritto nel codice.** 27 lingue, le stesse di KIPTV: i testi stanno in `i18n/strings/<lingua>.json`
  (riferimento `it.json`), quelli che KIPTV ha già (colori, Annulla, Chiudi…) in `i18n/borrowed.json` e si
  leggono dalle traduzioni di KIPTV. `python3 scripts/i18n_build.py` controlla (cancello duro: chiavi,
  segnaposto, a capo) e genera `res/values*/strings.xml`: **mai toccare gli strings.xml**. Un testo nuovo =
  aggiungerlo in tutte e 27 le lingue (le traduce l'agente, in linea) e rilanciare lo script. Khome segue la
  lingua della TV: risorse Android normali, niente caricamento a mano (più leggero). Il componente «Khome
  Loghi» (`logos/`) ha un testo solo, il suo nome: sta in `i18n/logos.json` (27 lingue) e lo stesso script
  scrive `logos/src/main/res/values*/strings.xml` (dal 29/11/2026; prima c'erano solo italiano e inglese).
- Da destra a sinistra dal primo giorno: `start`/`end`, mai `left`/`right`; le frecce seguono quello che si vede.
- Mai chiamare "cartelle" o "profili" le cose di KIPTV: sono playlist.

### Aspetto: Apple TV, misurato su Apple TV (rifatto due volte: 27/11 e notte del 28/11/2026)

L'utente ha bocciato la prima versione («non somiglia minimamente») e anche la seconda («meglio, ma
l'esperienza non è ancora come Apple TV»). La terza **non è "ispirata a": è misurata**. Il riferimento è la
Home vera di tvOS 27 sul simulatore, con misure, colori e tempi in **`APPLETV-REFERENCE.md`** (schermate in
`lab/ref/appletv/`). Chi tocca l'aspetto riparte da lì e confronta affiancato, non va a memoria.
Di KIPTV restano font, colori del tema, icone, K di caricamento. In pratica:

- **Home** (`HomeScreen.kt`): tre parti messe a mano, in dp fissi di uno schermo 960×540.
  - **Dock = un vetro unico attorno alla prima fila** (margine 26, rientro 19, raggio 33). 6 app per fila
    (tessere 125×70, distanza 24, margine 45). Con meno di 6 app il vetro è largo quanto serve e **centrato**
    (dock di iPad/Mac), mai una barra col buco. Nella dock **nessuna etichetta**.
  - **Griglia**: le file continuano sotto la dock (passo 126); il nome compare solo sotto la tessera a fuoco.
  - **Top Shelf a sezioni** (`TopShelf.kt`): titolo della sezione grigio + schede grandi (16:9 da 420×236,
    locandine 157×236, quadrate), barra di avanzamento dentro la scheda, titolo sotto la scheda a fuoco. Le
    schede sono elementi veri con il fuoco: "su" dalla dock arriva all'ultima usata, sinistra/destra scorrono
    quanto basta. App senza contenuti = la sua icona grande al centro.
  - **Movimento**: fuoco nella dock/shelf = dock in basso (y 396), sotto spunta la fila dopo; fuoco in griglia
    = la dock sale in cima (y 30) e lo shelf sparisce prima che la dock gli passi sopra; oltre la seconda fila
    la pagina si sposta solo del necessario (fila a fuoco fra y 180 e 376). `dockY`/`gridY` sono `Animatable`
    letti solo in posa e disegno: muovere la pagina non ricompone nulla.
  - **Su/giù delle tessere detti uno per uno** (`inColumn`): tutte le file esistono insieme e lo shelf resta
    "sopra" la griglia quando la pagina è alzata, una ricerca per posizione finirebbe ovunque.
- **Fuoco** (`AppTile.kt`): ingrandimento 1,2 con molla (`FocusSpring`), **ombra morbida** sotto, bordo
  chiaro in alto e velo di luce (`sheen`), niente cornici. OK premuto = la tessera cede un filo. App che si
  apre = la tessera viene avanti e il resto si spegne. "Sposta" = la tessera trema, le altre scorrono al posto
  (`slideToPlace`). Suoni di navigazione = quelli di sistema (`dpadClick`, muti se la TV li ha spenti).
- **Vetro senza sfocature dal vivo** (`design/Glass.kt`, è LA regola): quello che sta dietro a un pannello
  non si muove mentre il pannello è aperto, quindi lo schermo si **fotografa una volta** all'apertura
  (`Glass.capture`, un sesto della misura), si sfoca una volta su quella copia piccola, e ogni superficie di
  vetro (`Modifier.glass`) mostra il suo pezzo di quella foto + un velo + il bordo luminoso. La dock non ha
  foto: dietro ha solo lo sfondo, già liscio. **Ombre cotte** (`SoftShadows`: immagini piccole fatte una volta
  e stirate). Chi aggiunge un effetto lo cuoce, non lo calcola a ogni fotogramma.
- **Niente livelli con alpha**: ogni dissolvenza usa `CompositingStrategy.ModulateAlpha` o l'alpha del
  disegno (`PagePicture`). Un `graphicsLayer { alpha }` semplice tiene in memoria grafica un buffer grande
  come lo schermo (misurato: 8 MB l'uno, 24 MB in tutto prima della correzione).
- **Sfondo** (`PageMesh`): il campo scuro di Apple TV (grigio-azzurro in alto, caldo in basso, colori
  misurati), cotto in un'immagine 240×135 con grana contro le bande; in "dinamico" prende un 15% dei colori
  dell'app sotto il cursore (`BannerStore.ambient`, fatto al momento, ne restano 4).
- **Centro di controllo** (`QuickPanel`): non un pannello pieno ma **tessere di vetro in alto a destra**, che
  nascono dall'angolo della capsula dell'ora: una grande + capsule + app recenti. La Home dietro si attenua
  da sola (`covered` → `away`), la finestra non scurisce nulla (`NoWindowDim`). Ingressi e notifiche =
  pannello di vetro nello stesso angolo (`KhSheet`).
- **Menu di un'app** (`AppMenu`): lastra di vetro accanto alla tessera, righe senza fondo, quella a fuoco è
  una capsula bianca; le altre tessere si attenuano.
- **Elenchi = righe** (`KhRow`, alte 36: fascia tenue, bianca piena col fuoco + ombra). **Impostazioni = due
  metà** (`KhSplitPage`): titolo grigio in alto, a sinistra una grande tessera di vetro con l'immagine e due
  righe di spiegazione, a destra l'elenco. Pagine di sole parole centrate (`KhPage`), sullo stesso sfondo.
- Menu e pannelli **si chiudono animati** con Indietro (130 ms); una scelta li chiude subito.
- I pulsanti veri (un'azione sotto un testo) restano a pillola (`KhButton`).

### Vetro liquido (dal 29/11/2026)
- Da Android 13 i pannelli di vetro (menu, centro di controllo, fogli) passano da `design/LiquidGlass.kt`: un
  programma AGSL che piega il bordo come una lente sulla foto dello schermo presa all'apertura (`Backdrop.lens`).
  Sotto Android 13 resta il vetro sfocato di prima. Mai una libreria che ridisegna lo sfondo vivo a ogni
  fotogramma (Kyant, Haze): costa troppo sulle TV deboli.

### Due temi: Vetro (predefinito) e Carta (dal 29/11/2026)
- Scelta dell'utente (28/11): il tema di Apple TV si chiama **«Vetro»** (mai "Apple" a schermo); il secondo è in
  stile Google, **«Carta»**: superfici piene e tonali, fuoco = pillola azzurra chiara / bordo chiaro attorno alla
  tessera, niente vetro, niente riflessi (misure di Google TV in `APPLETV-REFERENCE.md`, ultima sezione).
- **Cambia solo come si disegna**: disposizione, tasti, logica restano identici. Un punto solo: `design/Look.kt`
  (`KhStyle`, letto con `LocalKhStyle`). `Modifier.glass(…, paper = …)` diventa da solo un rettangolo pieno in
  Carta; le immagini preparate (tessere, cartelle, Impostazioni) hanno la variante Carta nel nome del file.
- La scelta del colore (rosso, lime…) non c'è più: l'utente l'ha tolta. Resta lo sfondo: Dinamico / Semplice / Nero.
- Carta pesa meno di Vetro (Android 9: 9 ms a fotogramma contro 12-17).
- Opzioni nuove (valutate su Projectivy, `PROJECTIVY-NOTES.md`): «Nomi delle app» (solo quella selezionata /
  sempre), «All'accensione» (un'app all'avvio e al risveglio della TV, `system/BootApp.kt`), ingressi della TV
  come tessere (OK tenuto nel pannello Ingressi). Niente regolazioni al millimetro (richiesta dell'utente).

### Tessere delle app (dal 29/11/2026)
- **Mai loghi o immagini di altri marchi dentro Khome** (scelta dell'utente dopo la ricerca sulle regole di Play:
  `~/KIPTV-lab/khome-notes/tessere-fase1/REGOLE-MARCHI.md`; Khome sta sull'account Play di KIPTV). Ogni tessera di
  un'app di terzi nasce dall'immagine che l'app stessa dà alla TV.
- `BannerStore` la sistema da solo: margini per la scritta che tocca i bordi (`frame`), icona grande sul suo colore
  per le app da telefono (`iconTile`). Cambiato il disegno → alzare `ART_REV` (le immagini salvate si rifanno).
- App della TV senza marchio (antenna, lettore, foto, aiuto, browser, file): `SystemApps` le riconosce dal lavoro
  che fanno, `SystemArt` le disegna; cambiato il disegno → alzare `SYSTEM_ART_VERSION`. Vetro = icone nostre
  (`KhGlyphs`), **mai disegni di Apple**; Carta = icone di Google (Material Symbols: si aggiungono in
  `scripts/material/symbols/` e con `python3 scripts/make_material_glyphs.py`, mai ritoccate).
- La tessera della TV (ruolo TV) si apre coi **canali** (`VIEW TvContract.Channels`, `HomeActivity.open`): aperta dal
  suo ingresso normale l'app TV della Philips torna all'ultima sorgente (es. l'Apple TV), misurato il 29/11.
- Le app di sistema con solo l'ingresso «da telefono» e senza un lavoro riconosciuto non si mostrano
  (`AppsRepository.query`): sono aiutanti del produttore che la Home della TV nasconde (sulla Philips «LiveTV» =
  il lanciatore del tasto Netflix di MediaTek, che apre Netflix; condizioni d'uso; avviso legale).
- Ingressi nel Top Shelf: il logo del dispositivo grande sul suo tono (`SettingsArt.inputHero`), come l'icona di un'app.
- Righe del Top Shelf «adottate» (`TvProviderReader.adopt`): una riga pubblicata da un'app di sistema della TV i cui
  elementi aprono tutti UN'altra app va sotto la tessera di quell'altra app, e si apre lì (`ShelfCard.opens`). Sulla
  Philips: «Live TV», i canali visti di recente, la pubblica `com.mediatek.tv.service` (nascosta) e apre l'app TV.
  Le righe di app scaricate dall'utente restano sempre loro. Per leggere le righe su una TV senza toccarla: versione
  di sviluppo + `am broadcast -n com.kiptv.home.dev/com.kiptv.home.lab.ShelfDumpReceiver` (log `KHOME_SHELF`);
  prova sull'emulatore: feeder `--es cmd foreign --es component <app>/<activity>` e Khome dev con `--es fakeSystem lab.khome.feeder`.
- Prova sull'emulatore: le app vere della Philips non si installano lì (32 bit); si usano app finte con i banner
  veri (`~/KIPTV-lab/khome-notes/tessere-fase1/realart`, fuori dal repo) e `--es fakeSystem "pacchetto,…"` nella
  versione di sviluppo.

### Loghi dei dispositivi: componente aggiuntivo «Khome Loghi», FUORI dal Play (dal 29/11/2026)
- **Scelta dell'utente (29/11 pomeriggio)**: i dispositivi collegati (PS5, Xbox, Fire TV, Mi Box, onn, Google TV
  Streamer, Apple TV…) mostrano il **logo ufficiale**, ma **solo con un'app a parte, `com.kiptv.home.logos`, che
  non va MAI su Google Play** (si scarica da kiptv.app, come i pacchetti di icone di Projectivy). Khome resta senza
  loghi: è sull'account Play di KIPTV (regole in `~/KIPTV-lab/khome-notes/tessere-fase1/REGOLE-MARCHI.md`).
  Mai mettere un logo di marca in `app/`, nella scheda dello store, negli screenshot o nei video per Play.
- Modulo `logos/` (solo immagini, `hasCode=false`): sorgenti in `logos/art/<id>.svg` (da dove vengono:
  `logos/art/SOURCES.md`), fatte da `scripts/logos/import_logos.py` (Simple Icons e Wikimedia Commons, un solo
  contorno bianco), disegni Android da `python3 scripts/logos/make_logo_pack.py` (`--check` = controllo: le marche di
  `Devices.BRANDS` e i file devono coincidere). I disegni stanno in `logos/drawables/` (condivisi col componente e con
  l'APK del sito). Logo nuovo o cambiato → alzare `khome.logosVersion` in `gradle.properties` (Khome ridisegna le
  tessere quando cambia).
- **L'APK del sito (build `site`, sotto) ha i loghi DENTRO**: lì niente componente, la riga è solo Sì/No.
- Khome dal Play (`system/DeviceLogos.kt`) usa il componente solo se firmato come lei o con la chiave di caricamento
  di KIPTV (`TRUSTED_SIGNERS`, impronta 9261F051…: Khome dal Play è firmata da Google). Legge solo le immagini, mai codice. Il logo è bianco nel posto del disegno, il nome
  sotto, dimensioni «a pari peso» (stessa superficie per simboli e scritte) in `SettingsArt.input`; nel pannello
  Ingressi il logo piccolo al posto dell'icona. Impostazioni › Aspetto › «Loghi dei dispositivi» (solo se la TV ha
  ingressi): Sì/No col componente, senza «Aggiungi ›» con la pagina che dice dove trovarlo (`LOGOS_ADDRESS`,
  `kiptv.app/khome-logos`: pagina del sito da fare al lancio; quando si fa, va su **akode.dev** come la pagina di
  Khome, e `LOGOS_ADDRESS` si cambia nella stessa uscita).

### APK del sito (kiptv.app/khome) e aggiornamento automatico (dal 29/11/2026 sera)
- **Pagina di Khome su akode.dev dal 29/11/2026** (scelta dell'utente: Khome è un'app di AKode, non di KIPTV):
  `https://akode.dev/khome/` (repo `~/APP/akode-website`, cartella `khome/`, 23 lingue in `khome/strings.js`).
  `kiptv.app/khome` rimanda lì (301). **Download e manifest restano su kiptv.app per sempre** (scelta dell'utente):
  `kiptv.app/khome/download` (codice Downloader) e `kiptv.app/khome/latest.json` (le app installate lo leggono).
- **Scelta dell'utente (29/11)**: Khome esce PRIMA come APK sul sito (codice Downloader), coi loghi ufficiali dentro;
  il Play dopo (gennaio-febbraio 2027, dopo partita IVA e passaggio dell'account a «organizzazione», per evitare i 12
  tester). Il nome è **Khome** (h minuscola).
- ⛔ **Play Protect blocca l'APK scaricato (Downloader, browser) se dichiara un servizio di accessibilità o la lettura
  delle notifiche** («App bloccata per proteggere il tuo dispositivo», provato sulla Philips il 29/11; con adb non si
  vede, perché quel controllo vale solo per le installazioni da internet). Quindi la build `site` NON ha `HomeKeyService` né
  `KHomeNotifications` (`src/site/AndroidManifest.xml`, `tools:node="remove"`; `BuildConfig.HOME_SERVICE` e
  `NOTIFICATIONS` = false): niente Spegni/timer né pannello notifiche nel centro di controllo, e dove la Home di Google
  ha la precedenza la guida dice che il tasto Home resta della TV (`SetupStep.NO_SERVICE`). `scripts/site/publish.py`
  rifiuta un APK del sito che li contiene. Scelta dell'utente (29/11): sito senza i due, versione completa sul Play.
  Ogni prova dell'APK del sito si fa installandolo **da Downloader**, mai solo con adb.
- Build `site` in `app/build.gradle.kts`: la release con i loghi (`logos/drawables`), `BuildConfig.SITE`, firmata con
  la **chiave di caricamento di KIPTV** (`KHOME_SIGN_*` in `local.properties`, mai in git). Manifest suo in
  `src/site/` (permesso di installare, receiver dell'aggiornamento, FileProvider): la build Play non li ha.
  Verificato il 29/11: Play = 0 loghi e niente permesso; sito = 29 loghi, permesso, firma 9261f051….
- Aggiornamento automatico (`update/`, motore di KIPTV semplificato): legge `kiptv.app/khome/latest.json` ogni 6 ore
  (in `onResume`: le impostazioni di Android TV sono un pannello laterale e la Home dietro non va mai in stop),
  scarica, controlla lo SHA-256 (anche di un file già scaricato), chiede il permesso «installa app» se manca e
  riparte da solo, installa con una sessione di sistema; la versione nuova si riapre da sola
  (`UpdateReplacedReceiver`). Riga «Aggiornamenti» nelle Impostazioni (solo build `site`).
- **Codice Downloader di Khome: 9498040** (registrato dall'utente il 29/11, porta a `https://kiptv.app/khome/download`).
- Pubblicare: `python3 scripts/site/publish.py` (prova a vuoto), poi `--publish` (R2 `dl.kiptv.app/Khome-<v>-<code>.apk`,
  `_redirects` `/khome/download`, `khome/latest.json`, push del sito). Il versionCode sale a ogni uscita
  (`khomeVersionCode`). Lo script rifiuta APK di prova, firme diverse, http in chiaro, modifiche non committate.
- Prove sull'emulatore: `-Pkhome.updateTest=http://10.0.2.2:8765/latest.json -Pkhome.siteSignDebug=true
  [-Pkhome.versionCode=N]` (manifest servito dal Mac con `python3 -m http.server 8765`); mai per un APK pubblicato.
- La Philips ha la Khome del sito (chiave di KIPTV) dal 29/11 sera, ed è la sua Home di sistema. Una TV con Khome firmata
  con la chiave di sviluppo non accetta l'APK del sito sopra: serve disinstallare (si perdono dock e impostazioni).
- Pagine dei siti: bozze su rami a parte (kiptv-website `khome-page` in `~/KIPTV-lab/web-khome`, akode-website `khome`
  in `~/KIPTV-lab/akode-khome`), da unire a `main` solo dopo il sì dell'utente.

### Ingressi e «Sposta» (dal 29/11/2026)
- I nomi dei dispositivi li dà la TV (HDMI-CEC, massimo 14 caratteri): `system/Devices.kt` li rimette interi e ne
  ricava il disegno e il tono della tessera. **Mai loghi dei marchi dentro Khome** (vedi sotto, «Loghi dei
  dispositivi»). I dispositivi riconosciuti stanno nella Home da soli (`HomeModel.shownInputs`), quelli tolti
  dall'utente in `inputsOff`.
- «Sposta» attraversa griglia e dock (`MoveState.shifted`); alla conferma lo stato `settling` tiene a schermo
  l'ordine nuovo finché il salvataggio non torna: non toglierlo, senza la tessera salta e il fuoco si perde.
- Per provare i dispositivi sull'emulatore (non ha HDMI): versione di sviluppo con
  `--es fakeInputs "PlayStation 5,Amazon Fire T,Apple TV,HDMI 3"`; il servizio della Khome vera va spento durante
  la prova (tratta quella di sviluppo come «un'altra Home» e la rimanda indietro) e riacceso alla fine.

### Schermata Home: decisioni prese pagando (non rifarle al contrario)
- **Dock e griglia non sono liste "pigre"**: tutte le righe sono sempre composte e la posizione della pagina la
  decide `focusLanded()` in `HomeScreen.kt`. Con le liste pigre le pressioni veloci si perdevano (la riga dopo
  non esisteva ancora). In cambio le immagini si caricano solo a ±3 righe dal fuoco.
- **Ogni fila ha i fine corsa** (`Modifier.rowEnds`): senza, la ricerca del fuoco salta a tessere lontane.
- **Pagine e menu sono finestre** (`KhPage`, `KhPanel`, `AppMenu` = `Dialog`): la Home sotto tiene il suo fuoco.
- Dopo la chiusura di un menu la finestra ci mette a riavere il fuoco: `focusTile()` riprova per molti
  fotogrammi; quando un'app sparisce (nascosta, disinstallata) il fuoco torna alla prima della dock.
- Top Shelf: si legge **solo** `watch_next_program`, `preview_program` e i canali anteprima; mai la tabella
  `program` (guida TV: 22 mila righe sulla Philips). Si ascolta la bacheca solo mentre la Home è a schermo.
  Un link di una scheda può aprire solo l'app che l'ha pubblicata (`ShelfLauncher`).
- Il servizio risponde subito e posta il resto (`HomeKeyService`); `am force-stop` lo spegne (è Android);
  un aggiornamento dell'app no (provato).
- **Quello che c'è sulla TV arriva in un dato solo** (`AppsRepository.installed`: elenco app + "KIPTV c'è"):
  in due dati separati, per un istante la tessera di KIPTV spariva e si portava via il fuoco.
- **Lettore di schermo**: ogni testo che ripete il nome di un elemento a fuoco (etichetta sotto la tessera,
  nome dell'app nel Top Shelf, titolo sotto una scheda) e l'intestazione "Tutte le app" sono tolti dall'albero
  di accessibilità (`clearAndSetSemantics`). Lasciati, TalkBack ci si ferma: due pressioni per scendere, e da
  un'intestazione "su" perde la colonna. Un testo nuovo vicino a una tessera: o dice qualcosa in più (allora
  si unisce alla tessera) o si toglie. Si prova con TalkBack acceso e `hwkey.sh` (non `input keyevent`).

## Laboratorio (`lab/`)

- `lab/probe/` — mini-app della fase zero: `probe` (Home finta, servizio, lettura bacheca, ingressi; variante
  `safe` senza Home né servizi per le TV vere) e `feeder` (pubblica contenuti finti come KIPTV: utile per
  provare il Top Shelf). `lab/dummies/` — 30 app finte per riempire dock e griglia. `lab/perf/` — la stessa
  schermata in interfaccia classica e in Compose.
- `lab/d.sh` (adb sul dispositivo scelto con `KH_SERIAL`, default `emulator-5580`), `lab/hwkey.sh <codice>
  [secondi]` (telecomando "vero" simulato), `lab/focus.sh` (chi ha il fuoco: la versione di sviluppo lo scrive
  nel registro `KHOME`), `lab/page.sh <setup|settings|inputs|notifications|quick>` (apre una pagina, solo
  sviluppo), `lab/khome-measure.sh <etichetta>` (avvio, memoria, fotogrammi da ferma, lavoro di disegno),
  `lab/soak.py [giri] [minuti a riposo]` (prova di durata: "una notte come Home" accelerata, con la versione
  definitiva Home tramite il servizio: Home → frecce → OK → Home, poi a riposo),
  `lab/tv-readonly.sh <seriale>` e `lab/tv-home-test.sh <seriale> begin|log|end` (TV vere, con ripristino).
- Build: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :app:assembleDebug`
  (JBR 21). **Mai gradle in pipe** verso `tail`/`head`. Sviluppo = `com.kiptv.home.dev`, release = `com.kiptv.home`.
- Dal 28/11: `lab/build.sh [Debug|Release]` (compila con il lucchetto dei lavori pesanti, esito in una riga),
  `lab/run.py "passo,passo,…"` (UN telecomando "vero" tenuto aperto: frecce, ok, back, home, long, longhome,
  `shot:nome`, `rec:nome`/`stop` = filmato + fotogrammi, `focus`, `start`, `page:nome`), `lab/idle.sh [pacchetto]`
  (fotogrammi disegnati da ferma: devono essere 0), `lab/feed-art.sh` (dà al `feeder` locandine vere: il Top
  Shelf si giudica con le fotografie, non con i rettangoli colorati; poi `am start -n
  lab.khome.feeder/.MainActivity --es cmd direct --es to com.kiptv.home.dev.shelf`), `lab/tools/sheet.py`
  (foglio di fotogrammi numerati) e `lab/tools/compare.py` (Apple TV | Khome affiancati).
  Riferimento Apple TV: `~/KIPTV-lab/khome-notes/atv-drive.sh "passi"` comanda la Home vera sul simulatore.
- Nelle prove: **mai sequenze di tasti alla cieca**. Si parte da uno stato noto (`am force-stop` + avvio, o
  `page.sh`), si legge `focus.sh` o una foto prima di ogni OK. `am start` da solo non riporta in cima.

Trappole già pagate:
- **La versione di sviluppo non è la Home**: lì "home" apre la Home di Google e "back" esce da Khome, e i tasti
  dopo finiscono altrove (28/11: tre prove andate così). Per provarla da Home: avviarla, accendere il SUO
  servizio (`settings put secure enabled_accessibility_services com.kiptv.home.dev/com.kiptv.home.system.HomeKeyService`),
  e da lì **niente `start`/`force-stop`** (spegne il servizio). YouTube sull'emulatore non si chiude con Indietro.
- Le misure di memoria su `KHome_ATV` ballano di 15 MB da un avvio all'altro (heap nativo 29-44 MB con lo
  stesso APK): prima di credere a un peggioramento, misurare l'APK precedente nella stessa seduta.
- `adb shell input keyevent` **salta** il servizio di accessibilità: per provare il tasto Home usare
  `hwkey.sh` (172 = Home, 158 = Indietro, 103/108/105/106 = frecce, 353 = OK).
- Nello strumento `uinput` il comando `delay` retrodata il tasto: ogni pressione diventa "lunga". I
  tempi si danno dal lato del Mac (come fa `hwkey.sh`).
- Un `am start` verso un'attività già aperta non fa rieseguire il comando della sonda: usare `p.sh`.
- `KeyEvent.getDisplayId` è nascosto: chiamarlo fa chiudere il servizio a ogni tasto.

### Misurare un effetto sulla TV vera (dal 28/11/2026)
- `./gradlew :app:assembleLab` (o `lab/build.sh Lab`) = la versione ottimizzata come quella vera, pacchetto
  `com.kiptv.home.lab`, che si installa accanto senza toccare la Home. Con `--es lab "rest,lift,…"` spegne
  quegli effetti (`design/Lab.kt`, nomi nei `Lab.on("…")` del codice). `lab/abtv.sh "<effetti>"` la avvia sulla
  TV e fa due volte il giro di 40 frecce; `lab/phases.py` divide ogni fotogramma in lavoro del programma,
  preparazione dei comandi e scheda grafica. Alla fine: disinstallarla dalla TV.
- Telecomando Apple TV di prova: anche `hold` (0,7 s) = il menu di un'app; `long` (1,6 s) = l'app trema già.

## Emulatori e TV

- **`KHome_ATV`** (Android TV classico, Android 16, 2 GB, con TalkBack e Play Store senza account): creato per Khome, è mio. Porta 5580, senza
  finestra: `emulator -avd KHome_ATV -port 5580 -no-window -no-audio -no-snapshot -no-boot-anim -gpu swiftshader_indirect`.
- **`KIPTV_LowRAM_A9`** (Android 9, 1,5 GB, porta 5560): mio, per le misure "TV debole". Dentro c'è
  KIPTV collegata: non toccarla.
- **`Google_TV_Streamer_A14`** e gli altri `Google_TV_*`/`Television_*`: dell'utente. Solo con
  `-read-only` (quello che si fa sparisce alla chiusura) o su suo prestito.
- **Un emulatore alla volta**, e mai due istanze dello stesso (`pgrep -f qemu-system` deve essere vuoto
  prima di accenderne uno).
- TV vere del salotto (Philips Android TV `192.168.1.140:5555`, 1,7 GB, 32 bit): il debug di rete lo
  riaccende l'utente. Sulla Philips la Home di Google è già spenta da lui (usa un altro launcher). Dal
  27/11/2026 Khome (`com.kiptv.home`) è installata lì e la prova lui col telecomando: prima di installarci
  sopra guardare cosa c'è in primo piano; non cambiare chi è la Home né i servizi accesi. Mai OK alla cieca.
  L'utente non ha TV di altre marche.
