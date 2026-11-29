# Khome — piano

> Stato vivo del progetto. Aggiornarlo appena una voce cambia stato, con la data.
> Ultimo aggiornamento: 2026-11-27 notte (tappe 1-7 fatte e provate; tasto Home del telecomando vero confermato dall'utente sulla Philips; marchio deciso; app recenti di tutta la TV, scheda "Installa KIPTV", lettore di schermo e prova di durata fatti; **Play è l'ultima cosa**; vedi "Cosa resta" in fondo).

Khome è una Home per Android TV e Google TV ispirata ad Apple TV: una fila di app in primo piano
(la "dock"), sopra uno spazio tipo Top Shelf che mostra i contenuti dell'app a fuoco, sotto tutte le
altre app. Prende il posto della Home di sistema. App nuova, scritta da zero, separata da KIPTV.

Priorità, in ordine: **1) veloce e leggera** anche su TV da 1-2 GB (la Home è sempre in memoria),
**2) completa** come una Home di sistema, **3) curata** nei dettagli.

Fire TV: fuori dalla v1.

---

## 1. Fase zero — cosa ho provato e cosa è venuto fuori

Provato il 27/11/2026 con due mini-app usa e getta (`lab/probe`: una "sonda" che fa la Home finta e
legge i contenuti delle altre app; un "pubblicatore" che scrive contenuti finti come fa KIPTV) e due
versioni della stessa schermata per le misure (`lab/perf`).

Dove: emulatore **Android TV classico, Android 16** (`KHome_ATV`, creato per Khome), emulatore
**Google TV, Android 14** (quello dell'utente, avviato in sola lettura: nulla è rimasto), emulatore
**"TV debole" Android 9, 1,5 GB** (`KIPTV_LowRAM_A9`) per le misure.

Aggiunta del 27/11 sera: emulatore **Google TV, Android 16** (`KIPTV_Sport_TV` in sola lettura), dato
che l'utente non ha un Google TV vero. Stessi risultati di Google TV 14 per il tasto Home (catturato)
e per il "rimettiti davanti" (0,1 s). In più:
- **YouTube pubblica davvero** nella bacheca di sistema (17 video con titolo, miniatura e link) e
  KIPTV pure (15 "continua a guardare", 10 canali recenti, immagini dal suo fornitore leggibili).
- **App recenti**: la schermata di sistema "Dati sull'uso delle app" esiste ed elenca la nostra app
  ("Non consentito" → l'utente la accende col telecomando); una volta accesa, l'elenco delle ultime app
  usate si legge. **Notifiche**: la schermata "Accesso alle notifiche" esiste ed elenca la nostra app.
- Accendere il servizio a mano con la restrizione simulata: su Android 16 passa, su Google TV 14 no.
  (Da Android 15 il blocco per le app fuori dal Play usa un meccanismo nuovo che la mia simulazione
  potrebbe non riprodurre: resta da provare con un'installazione vera da file.)
- La finestra di sistema che conferma il servizio ha un testo che spaventa ("potrà leggere lo schermo,
  interagire con le app al posto tuo…") anche se il nostro servizio non può farlo: la **nostra**
  spiegazione prima di quella finestra è indispensabile.

**TV vera, 27/11 sera — Philips 43PUS8007** (Android TV 14, 32 bit, 1,7 GB; l'utente ci usa il
launcher Chill Hub con la Home di Google spenta). Fatto da solo, col telecomando "vero" simulato; alla
fine tutto disinstallato e stato della Home identico a prima (confronto automatico).
- **Lettura**: Netflix pubblica 15 schede, Prime Video 20, la TV stessa 10 canali in onda, KIPTV 20
  "continua a guardare" con le sue immagini. ⚠️ La tabella dei programmi TV lì ha **22.555 righe** e
  quella dei canali 373 (antenna + canali in streaming del produttore): Khome non deve mai leggerle
  intere, solo le file anteprima e "continua a guardare".
- **Ingressi**: 10, con i nomi veri ("Apple TV", "PlayStation 5", "Amazon Fire T", HDMI 1-4, i due
  sintonizzatori) e lo stato collegato/scollegato. La voce di sistema per aprirli esiste.
- **Tasto Home col servizio**: funziona, **0,1 s** dal rilascio del tasto alla nostra schermata, anche
  premuto a lungo. ⚠️ Lezione pagata: il servizio deve rispondere **subito**. Alla prima prova ha
  impiegato 0,7 s (apriva la schermata dentro la risposta) e il sistema, che aspetta mezzo secondo, ha
  aperto lo stesso la Home attuale sopra la nostra. Regola: nella risposta al tasto non si fa nulla,
  l'apertura parte un istante dopo.
- **Dove non c'è la Home di Google** (questa TV): la Home attuale è scelta col sistema normale e ha la
  stessa precedenza delle altre app. Qui la sola scelta di sistema basta.
- **Avvio di un'app minuscola**: ~1 s (6 s la primissima volta di una versione di prova). La TV vera è
  10 volte più lenta dell'emulatore.
- **Misure della schermata di prova** (TV sotto sforzo: un'app VPN dell'utente si riavviava ogni 3
  secondi, carico altissimo): classica 72 MB e 36 ms a fotogramma, Compose 66 MB e 42 ms, **lavoro
  totale uguale** (6,4 s contro 6,3). Le Impostazioni di sistema, nello stesso momento: 48 ms a
  fotogramma. La scheda grafica era libera (7 ms): lì il limite era il processore occupato da altro.
  ⇒ Compose confermato; in più vale la regola "meno lavoro possibile per fotogramma".
- Non provato: il tasto Home del **telecomando fisico** (serve una persona). Da fare alla tappa 2.

### 1a. Come si diventa la Home (e come si torna indietro)

| Strada | Android TV classico (16) | Google TV (14) | Note |
|---|---|---|---|
| **Scelta di sistema** ("Imposta come app Home predefinita?") | La finestra compare e la scelta viene salvata, **ma il tasto Home apre ancora la Home di Google** | Uguale | La Home di Google si è data la precedenza (priorità 2 contro 0 delle app normali): la scelta dell'utente non basta. Vale la pena chiederla lo stesso: su box senza la Home di Google funziona, ed è gratis |
| **Servizio di accessibilità** che vede il tasto Home | ✅ Funziona: Home corto e lungo arrivano a noi | ✅ Uguale | La Home di Google resta installata sotto, quindi c'è sempre una via di ritorno. Unica strada che un cliente normale può fare da solo col telecomando |
| …più "rimettiti davanti" quando compare la Home di Google (uscita da un'app con Indietro, riavvio) | ✅ In meno di 0,2 s; dopo un riavvio si mette davanti da sola | (stesso meccanismo, da provare sulla TV vera) | Il servizio riceve **solo** gli eventi della Home di Google, niente delle altre app |
| **ADB: spegnere la Home di Google** (`pm disable-user`) | ✅ Home corto apre la nostra, anche dopo un riavvio | ✅ Uguale | Strada da esperti (serve un PC). Home **lungo** non fa più nulla (il sistema cerca "tutte le app" solo nella Home di Google) |
| ⚠️ Trappola della strada ADB | Se la nostra Home viene disinstallata con quella di Google spenta: **schermo nero**, il sistema non riaccende la sua da solo | Uguale; sui Google TV veri c'è anche una procedura di configurazione che può andare in ciclo (resoconti di ottobre 2026) | Si esce solo con ADB (`pm enable …`). Per questo non la proponiamo mai ai clienti normali |

Altri fatti utili:
- I tasti mandati con `adb shell input keyevent` **saltano** il servizio di accessibilità: per le
  prove serve un telecomando "vero" simulato (`lab/hwkey.sh`).
- Accendere il servizio a mano dalle Impostazioni della TV: la voce c'è su entrambi. Per le app
  **installate fuori dal Play** Google TV 14 blocca l'accensione in silenzio (l'interruttore torna su
  "Off") e nelle Impostazioni della TV non c'è la voce per togliere il blocco: si sblocca solo con ADB.
  Su Android TV 16 la stessa prova è passata. ⇒ **Il Play Store è la strada principale**; l'APK fuori
  dal Play è per chi ha un PC.

### 1b. Cosa si riesce a leggere dei contenuti delle altre app

- Con il permesso normale "leggere i programmi TV" (`READ_TV_LISTINGS`, il sistema lo chiede con una
  finestra sua: "Consentire a Khome di leggere tutti i programmi TV?") la sonda legge, di **tutte** le
  app: la fila "Continua a guardare" di sistema (titolo, immagine, a che punto si è, link per
  riprendere), le file anteprima delle app, i loro loghi. ✅ Su Android TV 16 e su Google TV 14.
- Su Google TV ha letto le schede **della KIPTV vera** (3.9) installata lì: titoli, avanzamento e link
  `kiptv://play/movie/…` pronti da aprire. Quindi **il Top Shelf di KIPTV funziona già con la KIPTV di
  oggi**, senza toccarla.
- Senza permesso: zero righe. I permessi "da sistema" (vedere tutto, cronologia) non si ottengono.
- Su Google TV le file delle app risultano "non approvate" (lì la Home di Google non le usa): Khome
  deve tenere una **sua** lista di cosa mostrare, non fidarsi di quel segno.
- Da verificare sulla TV vera: quali app grandi scrivono davvero lì (Netflix, YouTube, Prime,
  Disney+). Resoconti del 2025 dicono di sì; Google ha annunciato che la vecchia fila "Continua a
  guardare" perde il supporto nella seconda metà del 2027 (non è chiaro se sparisce dal dispositivo).

### 1c. Regole di Google (Play e Android 17)

- **Play, servizio di accessibilità**: non è vietato usarlo per "se premo Home apri la mia Home"
  (regola fissa "se succede X fai Y": esplicitamente ammessa). Servono: dichiarazione nel modulo di
  Play Console con un video, spiegazione chiara **dentro l'app** prima di accenderlo, consenso
  dell'utente, e non dichiararsi "strumento per disabili". Vietato: cambiare impostazioni di nascosto,
  impedire la disinstallazione, ingannare. Precedenti vivi su Play oggi: Projectivy Launcher, Button
  Mapper, tvQuickActions. Nessun caso trovato di launcher TV rimosso per questo. Resta a discrezione
  di chi fa la revisione.
- **Android 17**: nessun cambiamento documentato sul tasto Home. Novità: con la "Protezione avanzata"
  accesa (la accende l'utente) i servizi di accessibilità che non sono strumenti per disabili vengono
  spenti. Non si sa se esiste sulle TV.
- **Verifica dello sviluppatore** per le app fuori dal Play: oggi solo telefoni e tablet in 4 paesi;
  nel mondo "nel 2027". Chi è su Play deve comunque essere registrato (lo siamo già).
- **Elenco di tutte le app** (`QUERY_ALL_PACKAGES`): ammesso per le app il cui scopo è lanciare altre
  app; va dichiarato.
- Nessuna regola Play che vieti i launcher per TV.

Fonti e dettagli: rapporto di ricerca del 27/11/2026 (riassunto qui; i link principali sono nella
sezione 8).

### 1d. Con che tecnologia scriverla (misurato)

Stessa schermata (10 schede grandi, dock da 8, griglia da 30) scritta in due modi, sull'emulatore da
1,5 GB:

| | Interfaccia "classica" | Compose (quella di KIPTV) |
|---|---|---|
| Memoria a riposo | 37 MB | 42 MB (46 precompilata) |
| Avvio a freddo | ~0,09 s | ~0,13 s |
| Peso dell'app | 26 KB | 950 KB |

Per confronto, la Home di Google a riposo: **80 MB** (classica) e **134 MB** (Google TV).
La fluidità sull'emulatore non è misurabile in modo affidabile (numeri ballerini): si misura sulla
Philips alla tappa 1.

**Scelta: Compose "nudo"** (solo le fondamenta, senza le librerie di componenti Material/TV). Costa
5-10 MB e pochi centesimi di secondo all'avvio, e in cambio Khome riusa così com'è l'identità di KIPTV
(K di caricamento, icone, badge, font, temi, gestione del fuoco). L'esperienza di KIPTV dice che sulle
TV vere il limite è la scheda grafica, non la memoria: contano le regole della sezione 3, non il
motore. Soglia di ripensamento alla tappa 1: se sulla Philips non regge il budget, si passa
all'interfaccia classica prima di costruire altro.

---

## 2. Tappa 0-bis — TV vere

✅ Fatta il 27/11/2026 sulla Philips (risultati nella sezione 1). Gli script restano per rifarla su
altre TV: `lab/tv-readonly.sh <seriale>` (sola lettura) e `lab/tv-home-test.sh <seriale> begin|log|end`
(tasto Home col servizio, con ripristino e confronto prima/dopo).

---

## 3. Scelte tecniche (decise, con il perché)

- **Kotlin + Compose nudo**, una sola schermata-attività, niente librerie pesanti (niente Hilt, Room,
  WorkManager, Material). Vedi 1d.
- **Android 8 o più** (`minSdk 26`): le file delle app esistono da lì.
- **Zero lavoro in background**: nessun servizio in più, nessun compito programmato, nessuna rete di
  suo. Khome lavora solo quando è a schermo. Unica eccezione: il servizio di accessibilità, che non fa
  nulla finché non arriva il tasto Home.
- **Regole per la scheda grafica** (la lezione di KIPTV sulle TV deboli):
  niente sfocature dal vivo; niente strati trasparenti grandi; sfondo = **un'immagine sola già
  pronta** (scurita/sfocata una volta, quando cambia, e salvata); **zero fotogrammi a riposo** (nessuna
  animazione che gira da ferma); ogni punto dello schermo disegnato al massimo ~2 volte; si disegna a
  1080p anche sui pannelli 4K; animazioni del fuoco solo su scala e posizione.
- **Budget** (Philips, 1,7 GB): memoria a riposo ≤ 60 MB; Home premuto → Khome visibile ≤ 0,3 s; avvio a
  freddo ≤ 1,5 s; scorrere la dock senza scatti; nessun risveglio a schermo spento.
  **Misurato il 27/11/2026 sulla Philips sotto sforzo** (la VPN dell'utente in ciclo, carico ~65), versione
  completa: appena installata 66 MB e avvio 1,1-1,5 s; **precompilata, come arriva dal Play: 47 MB e
  0,8-1,1 s**; assestata dopo qualche minuto 52 MB; 0 fotogrammi da ferma; navigazione 36-40 ms a fotogramma
  (le Impostazioni di sistema nello stesso momento: 48 ms). Con il "profilo di base" messo nell'app la
  sera stessa (`app/src/main/baseline-prof.txt` + profileinstaller): **avvio 0,6-0,8 s, 46 MB**.
- **Elenco app**: dal sistema (app TV e app "da telefono" installate a mano), tenuto in memoria,
  aggiornato dagli avvisi di installazione/rimozione ricevuti solo mentre Khome vive. Icone e banner
  salvati su disco già rimpiccioliti.
- **Ordine e preferenze**: un file piccolo, niente database.
- **Diventare la Home**: vedi sezione 4.
- **Identità KIPTV**: font, 12 temi, K di caricamento, icone, badge copiati dai file **generati** di
  KIPTV con uno script (come fa l'app Windows), mai ritoccati a mano. 27 lingue con lo stesso sistema
  di KIPTV (file JSON, chiavi `khome.*`), da destra a sinistra dal primo giorno.
- **Firma**: stessa chiave di KIPTV. ⚠️ KIPTV ha **due** firme in giro: quella del Play (la tiene
  Google) e quella degli APK fuori dal Play. Il canale diretto riconosce entrambe (sezione 5).
- **ID dell'app** proposto: `com.kiptv.home` (non si può più cambiare dopo il primo invio a Play:
  confermare prima).

---

## 4. Come Khome diventa la Home, per chi la usa

Primo avvio guidato, in quest'ordine:

1. **Chiede la scelta di sistema** (finestra "Imposta come Home predefinita") **solo dove può
   funzionare**, cioè dove nessun'altra Home ha la precedenza. Dove c'è la Home di Google il passo si
   salta: provato, dopo il sì la TV salta alla Home di Google e interrompe la guida senza ottenere nulla.
   Poi controlla se il tasto Home arriva davvero a Khome. Se sì: finito.
2. Se no: **spiega con parole chiare** cosa fa il servizio ("Khome guarda solo il tasto Home del
   telecomando e la comparsa della Home originale, per mettersi davanti; non legge lo schermo né
   quello che scrivi"), chiede il consenso e porta alla schermata di sistema per accenderlo.
3. Per gli esperti, in una pagina a parte: la strada ADB, con l'avviso della trappola e il comando per
   tornare indietro.

Tornare indietro, sempre a portata di mano in Impostazioni di Khome › "Torna alla Home originale":
spegne il servizio (lo fa Khome da sola), rilascia la scelta di sistema, apre la Home originale.
Con la strada del servizio, anche disinstallando Khome la TV torna alla Home originale da sola.

Regole fisse:
- Khome **non chiede mai** a un cliente normale di spegnere la Home di sistema.
- Il servizio fa solo tre cose: Home corto → Khome; Home lungo → pannello rapido di Khome; Home di
  sistema comparsa → Khome davanti. Niente lettura dello schermo (`canRetrieveWindowContent=false`),
  eventi solo dai pacchetti della Home di sistema.
- Se il servizio viene spento (da un aggiornamento della TV, dalla Protezione avanzata), Khome se ne
  accorge alla prima apertura e lo dice, senza insistere.

---

## 5. Top Shelf di KIPTV — canale diretto fra le due app

Cosa c'è già (visto con KIPTV 3.9, `android/app-tv/…/homescreen/`): KIPTV scrive nella bacheca di sistema
"Continua a guardare" (film ed episodi), una sua fila (canali visti di recente oppure tendenze,
secondo la scelta "Home di Android TV" della playlist), le immagini servite da un suo fornitore, link
`kiptv://play/…` e `kiptv://detail/…` che aprono direttamente il contenuto. Playlist bloccata col PIN
o uscita dall'account: ritira tutto.

**Tappa 3 (subito, senza toccare KIPTV):** Khome legge quelle righe dalla bacheca di sistema, come per
le altre app.

**Tappa 4 (canale diretto, cambia anche KIPTV):** provato in fase zero con le due mini-app.

- **Chi parla**: è KIPTV che **spinge** il suo scaffale a Khome quando cambia (già oggi lo ricalcola
  con calma mentre è aperta). Khome non sveglia mai KIPTV: tiene l'ultima copia su disco. Così nessuna
  delle due lavora in background.
- **Cosa passa** (scelta dell'utente del 27/11: lo stesso che KIPTV pubblica oggi, cioè la scelta "Home
  di Android TV" della playlist): le stesse sezioni delle righe di sistema, ognuna con titolo, immagine,
  avanzamento, link; più lo **stato**: normale / nessun accesso / **bloccata col PIN**. Il formato è in
  testa a `app/.../shelf/DirectShelf.kt`.
- **PIN**: una playlist bloccata manda scaffale **vuoto** con lo stato "bloccata" (anche mentre è
  aperta, anche se il blocco viene acceso dopo): Khome cancella la copia su disco e mostra solo "Apri
  KIPTV". È la stessa regola di oggi verso la bacheca di sistema; il biglietto del cancello non cambia.
- **Sicurezza**: ognuna delle due app controlla che l'altra sia firmata con una delle nostre due
  chiavi (elenco delle impronte dentro l'app), in entrambe le direzioni. Provato: stessa firma
  accettata, firma diversa rifiutata sia in lettura sia in scrittura. Non basta il permesso "stessa
  firma" di Android, perché KIPTV del Play e KIPTV APK hanno firme diverse.
- **Aprire**: Khome lancia il link che riceve, verso `TvActivity` di KIPTV; ci pensa KIPTV a
  controllare PIN, parental control e scadenza della richiesta, come oggi.
- **Primo avvio** (Khome installata dopo, KIPTV mai aperta da allora): Khome mostra le righe della
  bacheca di sistema, se ci sono, altrimenti la scheda "Apri KIPTV".
- Lato KIPTV sono pochi file accanto a `HomeScreenPublisher` (stessa lista di schede, un destinatario
  in più) ed esce con una release normale. Fino ad allora vale la tappa 3.

---

## 6. Cosa fa una Home di sistema, e cosa entra nella v1

| Cosa | v1 | Note |
|---|---|---|
| Dock con le app preferite, KIPTV per prima | ✅ | |
| Scheda "Installa KIPTV" quando KIPTV non c'è | ✅ 27/11 | Al posto di KIPTV nella dock, col segno di scaricamento. OK apre la pagina di KIPTV su Google Play (dove Play manca: l'indirizzo kiptv.app/android). A fuoco, il Top Shelf mostra le schermate vere di KIPTV e le frasi della sua scheda sugli store, in 27 lingue. "KIPTV c'è?" si chiede al sistema per nome dell'app: vale per Play e per l'APK. Si può spostare e nascondere (torna da "App nascoste"). Installata KIPTV, la scheda diventa l'app, nello stesso posto |
| Top Shelf dell'app a fuoco (KIPTV + le app che pubblicano contenuti) | ✅ | Serve il permesso "leggere i programmi TV"; senza, resta la grafica dell'app |
| Tutte le app, comprese quelle installate a mano e "da telefono" | ✅ | Provato: l'elenco completo si legge |
| Sposta / aggiungi alla dock / nascondi | ✅ | Come "Sposta" delle playlist: sinistra/destra, OK conferma, Indietro annulla |
| Disinstalla, Info app, Apri nel Play Store | ✅ | Passa dalla finestra di sistema |
| App nuove e rimosse compaiono/spariscono da sole | ✅ | |
| Impostazioni della TV (rotellina) | ✅ | Apre quelle di sistema |
| Impostazioni di Khome (tema, sfondo, lingua, dock, Home originale) | ✅ | |
| Ora, stato Wi-Fi/rete | ✅ | Senza permessi speciali |
| Ingressi HDMI / sorgenti | ✅ dove la TV li espone | Sull'emulatore non ce ne sono: da provare sulla Philips. Si apre anche il selettore di sistema |
| Pannello rapido su Home lungo (impostazioni, ingressi, spegni schermo) | ✅ | Solo con la strada del servizio |
| Primo avvio guidato | ✅ | Sezione 4 |
| Temi KIPTV + sfondo (nero, a tema, colore dell'app a fuoco) | ✅ | Sfondi sempre "già pronti", mai effetti dal vivo |
| 27 lingue, da destra a sinistra | ✅ | |
| Ricerca vocale / assistente | ✅ solo il pulsante | Apre quella di sistema |
| Notifiche | ✅ | Si leggono (provato). Serve un permesso speciale che l'utente dà a mano; Khome lo chiede solo quando si apre il pannello notifiche e, dove la schermata manca, la voce resta nascosta |
| App recenti | ✅ 27/11 | Senza permessi: le ultime app aperte **da Khome**. Con l'"accesso ai dati di utilizzo" (Impostazioni di Khome › App recenti: spiegazione, poi la schermata di sistema): le ultime usate su tutta la TV, comunque aperte. Si legge solo all'apertura del pannello rapido, nulla viene conservato |
| Cartelle di app, più pagine | ⏭ dopo | |
| Sfondi con foto dell'utente, salvaschermo | ⏭ dopo | |
| Profili / blocco app col PIN | ⏭ da decidere | Scelta di prodotto |
| Consigli/pubblicità di Google, file "sponsorizzate" | ❌ mai | È uno dei motivi per cui esiste Khome |
| Cast, account Google, aggiornamenti di sistema | — | Restano del sistema: con la strada del servizio continuano a funzionare perché la Home originale resta sotto |

---

## 7. Tappe (ognuna si prova da sola)

| # | Tappa | Come si prova | Stato |
|---|---|---|---|
| 0 | Fase zero su emulatori | Questo documento | ✅ 27/11/2026 |
| 0-bis | TV vere: lettura + tasto Home | Sezione 1 | ✅ 27/11/2026 sulla Philips, **anche col telecomando fisico** (provato dall'utente: "il tasto home funziona") |
| 1 | **Scheletro**: Khome parte come app normale, dock e griglia con le app vere, le apre; fuoco e scorrimento. Misure sulla Philips contro il budget | La apri dalla Home di oggi, giri fra le app, ne apri una. Tabella delle misure | ✅ 27/11/2026: su emulatore (36 app) e sulla Philips. Philips sotto sforzo: avvio 0,5-1,0 s, 40 MB a riposo, 0 fotogrammi da ferma; navigazione 40 ms a fotogramma come le Impostazioni di sistema nello stesso momento (processore occupato dalla VPN, scheda grafica libera) |
| 2 | **Diventare la Home e tornare indietro**: primo avvio guidato, servizio, controllo "sono davvero la Home?", ripristino | Home da dentro qualunque app → Khome; riavvio → Khome; "Torna alla Home originale" → tutto come prima; disinstallazione senza restare bloccati | ✅ 27/11/2026 su emulatore Android TV 16: guida al primo avvio passando dalle schermate vere di sistema, Home da dentro le app, ritorno con Indietro, riavvio, Home lungo, "Torna alla Home originale" in un passo, disinstallazione senza restare bloccati. Da fare con l'utente: telecomando fisico sulla Philips |
| 3 | **Top Shelf dalla bacheca di sistema**: KIPTV (versione di oggi) e le altre app; apre il contenuto | A fuoco su KIPTV vedi "continua a guardare", OK riprende il film; a fuoco su un'altra app vedi le sue schede | ✅ 27/11/2026: emulatore e Philips con i contenuti veri di KIPTV, Netflix e Prime Video; il link di KIPTV parte (sulla Philips KIPTV era scollegata: riproduzione da riprovare) |
| 4 | **Canale diretto con KIPTV** (cambia anche KIPTV): scaffale completo, blocco PIN, uscita dall'account | Playlist bloccata → scaffale vuoto subito; cambio playlist → scaffale cambia; firma diversa → rifiutata | ✅ lato Khome 27/11/2026 (ricezione, firma, stati, anche mentre Khome si sta avviando). Lato KIPTV scritto e provato con la KIPTV vera su emulatore, **non applicato**: sta in `kiptv-side/khome-channel.patch` |
| 5 | **Gestione app**: sposta, dock, nascondi, disinstalla, info; installate a mano | Installi un'app a mano: compare; la sposti, la nascondi, la disinstalli | ✅ 27/11/2026 su emulatore: menu con OK lungo, Sposta (frecce, OK conferma, Indietro annulla), dock, nascondi/mostra, info, disinstalla, ritorno del fuoco |
| 6 | **Sistema**: ora, rete, impostazioni TV e di Khome, ingressi HDMI, pannello rapido | Cambi ingresso da Khome; Home lungo apre il pannello | ✅ 27/11/2026: rete, notifiche (con spiegazione e permesso), pannello rapido su Home lungo con le app recenti, ingressi provati sulla Philips coi nomi veri. Recenti: app aperte da Khome, oppure di tutta la TV con l'accesso ai dati di utilizzo (provato su emulatore Android TV 16: la schermata di sistema esiste) |
| 7 | **Identità**: 12 temi, font, K di caricamento, icone, badge, sfondi, animazioni del fuoco; 27 lingue + arabo | Confronto a schermo con KIPTV; giro in arabo; controlli `audit_*` | ✅ 27/11/2026: 12 temi, sfondo nero/tema/dinamico (sempre un colore piatto), K all'avvio, icone e font di KIPTV, 27 lingue complete e controllate, arabo provato (tutto specchiato). **Marchio deciso dall'utente**: icona = quella di KIPTV, banner = la scritta con K e H maiuscole nello stile del logo KIPTV (K rossa del logo + "Home" nello stesso carattere, Outfit Black). **29/11/2026: logo e nome diventano "Khome", h minuscola** (scelta definitiva dell'utente) |
| 8 | **Play**: testi, dichiarazione del servizio con video, scheda, prova chiusa | Invio alla revisione | ⏸ **ultima cosa da fare** (scelta dell'utente, 27/11). Risposte e testi pronti in `play/PLAY-NOTES.md` (dichiarazione del servizio, permessi, scheda IT/EN). Da fare con l'utente: creare l'app su Play **con la stessa chiave di KIPTV**, video per il modulo, screenshot, prova chiusa |
| 9 | **Rifinitura sulle TV deboli**, prove lunghe, pubblicazione | Notte accesa senza crescita di memoria; budget rispettato | 🟡 27/11/2026: profilo di base dentro l'app; Philips sotto sforzo, versione finale: **avvio 0,6-0,8 s, 46 MB, 0 fotogrammi da ferma**. Da fare: prova lunga di una notte come Home, TalkBack, telecomando fisico, TV di altre marche |

---

## 8. Rischi aperti

- **Revisione di Play sul servizio di accessibilità**: ammesso dalle regole e con precedenti, ma decide
  chi revisiona. Piano B: Khome esce comunque come "Home da aprire" + strada ADB.
- **Aggiornamenti delle TV** che spengono il servizio o rompono la cattura (successo a Projectivy su
  alcune TV nel 2026): Khome deve accorgersene e dirlo, mai lasciare l'utente senza Home (con la strada
  del servizio non può succedere: sotto c'è sempre la Home originale).
- **Telecomandi diversi**: su alcune marche il tasto "casa" manda un altro codice (Xiaomi: "tutte le
  app"). Va provato marca per marca; il servizio deve riconoscere più tasti.
- **"Lampo" della Home originale** dopo Indietro o al riavvio: 0,2 s sull'emulatore, da misurare sulla
  TV vera.
- **Bacheca di sistema**: Google la sta abbandonando sul suo Google TV (2027). Il canale diretto con
  KIPTV non ne dipende; per le altre app sì.
- **APK fuori dal Play**: su Android TV 13-14 il servizio non si accende senza ADB.

Fonti principali (lette il 27/11/2026): regole Play sull'accessibilità
(support.google.com/googleplay/android-developer/answer/16585319 e /answer/10964491); novità Android 17
(developer.android.com/about/versions/17/features); verifica sviluppatori
(developer.android.com/developer-verification/guides/faq); codice del fornitore TV di Android
(android.googlesource.com/platform/packages/providers/TvProvider); annuncio Google del 19/05/2026 sulla
fila "Continua a guardare"; istruzioni di FLauncher (gitlab.com/flauncher/flauncher).

---

## 9. Scelte di prodotto

Decise dall'utente il 27/11/2026:

1. **La strada normale per i clienti è il servizio di accessibilità** (sì).
2. **Khome è gratis per tutti.** Niente acquisti, niente legame col Premium.
3. **Il Top Shelf di KIPTV mostra la scelta "Home di Android TV" della playlist, come oggi** (una cosa
   alla volta: continua a guardare + canali recenti, oppure le tendenze). Non tutto insieme.
4. **Nome: Khome**, con la h minuscola, nel logo e in ogni testo (scelta definitiva dell'utente del 29/11/2026;
   dal 27/11 era con K e H maiuscole). ID dell'app `com.kiptv.home` (proposto, diventa definitivo al primo invio a Play).
   **Icona e banner come KIPTV**, con la scritta di Khome al posto di "KIPTV".
5. **Notifiche e app recenti entrano nella v1**: «fai tutto, voglio uscire con un prodotto finito».
   Vale come regola generale: la v1 è un prodotto finito, non una prima versione ridotta.
6. Dispositivi veri: **solo la Philips** (Android TV) con la Fire TV Stick collegata. Google TV si
   prova sugli emulatori.

7. **La pubblicazione su Play è l'ultima cosa da fare**: prima il prodotto finito.
8. **Scheda "Installa KIPTV"** per chi non ha KIPTV: grafica accattivante con le schermate dell'app nel Top
   Shelf; i nuovi la scaricano da Google Play; chi l'ha già (da Play o da APK) non la vede.

Ancora aperte: nessuna.

---

## 10. Cosa resta (al 29/11/2026 mattina)

Fatto il 27/11 sera/notte (dopo la prima sessione): telecomando fisico confermato dall'utente; marchio;
app recenti di tutta la TV; scheda "Installa KIPTV"; lettore di schermo; prova di durata.

Con l'utente:
- **Guardare il terzo aspetto** (notte del 28/11, sotto "Aspetto misurato su Apple TV") e dire cosa non torna.
  Sulla Philips va installato: la TV era spenta e non l'ho toccata.
- **KIPTV**: applicare `kiptv-side/khome-channel.patch` quando si decide in quale release farla uscire.
- **KIPTV sulla Philips è scollegata** ("Collega la TV"): la riproduzione dal Top Shelf lì è da riprovare
  dopo averla ricollegata.
- **Play, per ultimo**: creare l'app con la stessa chiave di KIPTV, video per la dichiarazione del servizio,
  screenshot (`play/PLAY-NOTES.md`). Alla dichiarazione dei permessi va aggiunto l'accesso ai dati di utilizzo.
  Dal 28/11 il servizio fa anche lo standby (Spegni, timer): testo e passi del video già aggiornati lì.
- **Philips**: «Spegni» e timer lì chiedono di accendere il servizio di accessibilità (Khome è la Home senza);
  accenderlo o no lo decide l'utente. Il salvaschermo di Khome lo sceglie l'utente nelle impostazioni della TV.
- Icone per le app più famose: fatte il 29/11 (sotto, «tessere personalizzate»); da guardare sulla Philips.

Da fare (tecnico):
- **Misurare il nuovo aspetto sulla Philips** (fotogrammi in navigazione, memoria, tempo di apertura di menu e
  centro di controllo: lì si fotografa e si sfoca lo schermo) quando l'utente non la sta usando.
- Firma di rilascio, numerazione. Git c'è dal 29/11/2026 pomeriggio (solo locale, niente remoto, richiesta
  dell'utente per vedere le modifiche in VS Code; `lab/ref/` resta fuori: ~800 MB di schermate).
- Componente «Khome Loghi» (serve solo a Khome dal Play): pagina `akode.dev/khome-logos` (era `kiptv.app/khome-logos`: cambiare `LOGOS_ADDRESS`) + codice Downloader al lancio
  sul Play; impronta della chiave di caricamento già in `DeviceLogos.TRUSTED_SIGNERS` (29/11).
- Telecomandi che mandano un altro codice per "casa" (Xiaomi) e TV di altre marche: l'utente non ne ha, si
  vedrà dalle segnalazioni dopo l'uscita. Google TV vero: solo emulatori.
- La scheda "Installa KIPTV" su una TV senza Google Play mostra l'indirizzo: mai vista su un dispositivo vero.

Prove fatte il 27/11 notte (emulatore Android TV 16):
- **Scheda "Installa KIPTV"**: compare senza KIPTV, apre Google Play, si nasconde e torna da "App nascoste";
  con l'APK vero di KIPTV 4.0 installato mentre la Home è a schermo diventa l'app senza perdere il fuoco, e
  torna scheda se KIPTV viene disinstallata; tedesco (testi lunghi) e arabo (specchiato) a posto.
- **Lettore di schermo (TalkBack vero, telecomando simulato "vero")**: prima servivano due pressioni per
  scendere (si fermava sull'etichetta sotto la tessera, doppione del nome, e sull'intestazione "Tutte le
  app", da cui "su" perdeva la colonna). Corretto: un tasto = uno spostamento; OK apre, Indietro torna, OK
  tenuto apre il menu. Resta diverso solo "giù" dal Top Shelf: col lettore acceso va all'app più vicina,
  non a quella da cui si era saliti (lo decide TalkBack).
- **Un aggiornamento dell'app non spegne il servizio** del tasto Home (provato: installata sopra, il
  servizio resta acceso e collegato).
- **Prova di durata** (`lab/soak.py`, registri in `lab/logs/soak-1127*.log`), versione definitiva come Home
  tramite il servizio, telecomando simulato "vero": 300 giri (Home → frecce → OK → Home, ogni tanto Home
  tenuto o doppio) in 28 minuti: **Home fallito 0 volte, processo mai morto, 0 crash, 0 blocchi, memoria
  35-37 MB dall'inizio alla fine**, memoria dell'emulatore stabile; poi 12 minuti a riposo: 12 fotogrammi
  (l'orologio, uno al minuto), 0,55 s di processore, stesso processo. Un primo giro si era fermato a 400
  giri puliti perché **si è piantato l'emulatore** (la macchina virtuale non rispondeva più nemmeno ad adb):
  rifatto col controllo della memoria dell'emulatore, non si è ripetuto.

### 29/11 notte: la pagina di Khome su akode.dev

- Scelta dell'utente: Khome è un'app di AKode, non di KIPTV, quindi la pagina passa da kiptv.app/khome ad
  **akode.dev/khome** (stessi testi, 23 lingue, grafica di akode); kiptv.app/khome rimanda lì (301).
- Download (`kiptv.app/khome/download`, codice 9498040) e `kiptv.app/khome/latest.json` restano su kiptv.app (scelta dell'utente).

### 29/11 sera, 1.2: loghi nel Top Shelf, tessera TV sui canali, via gli aiutanti di sistema

- Segnalato dall'utente sulla Philips: (1) nel Top Shelf degli ingressi non c'era nulla → ora il logo grande sul tono
  del dispositivo (Vetro e Carta, disegno del tipo se non c'è logo; provato sull'emulatore); (2) «Live TV» (tessera TV)
  apriva l'Apple TV → l'app TV torna all'ultima sorgente, ora si apre coi canali (confronto sulla Philips: prima HDMI 2,
  dopo antenna); (3) «LiveTV» apriva Netflix → era `com.mediatek.tv.service`, il lanciatore del tasto Netflix: le app di
  sistema solo «da telefono» senza un lavoro riconosciuto non si mostrano più.
- 1.3: i canali recenti della Philips («Live TV», pubblicati dal componente nascosto) ora stanno sotto la tessera della
  TV e si aprono (prima, anche sotto «LiveTV», toccarli non apriva nulla: la scheda può aprire solo chi l'ha
  pubblicata). Provato sull'emulatore con una riga di prova; letta la riga vera della Philips senza toccarla.

### 29/11 sera, dopo: online, poi il blocco di Play Protect e la 1.1 senza servizio

- Pubblicati la pagina kiptv.app/khome (23 lingue), l'APK 1.0 (2) e la scheda su akode.dev. Prova vera sulla Philips col
  codice 9498040 dal Downloader: **Play Protect ha bloccato l'installazione** (servizio di accessibilità + lettura notifiche).
  Una versione senza i due, servita dal Mac e installata dal Downloader, è passata. Scelta dell'utente: **APK del sito senza
  i due** (1.1, versionCode 4), Khome completa solo dal Play. Fatto e provato sull'emulatore (centro di controllo senza
  Spegni/timer/notifiche, guida «Il tasto Home resta della TV»); pagina aggiornata (4 frasi, 23 lingue).
- La Philips ha avuto per qualche minuto una 1.1 di prova (versionCode 3): per questo la 1.1 vera è il 4.

### 29/11 sera: APK sul sito coi loghi dentro, aggiornamento automatico, pagine

- Scelte dell'utente: nome **Khome**; repo GitHub privato `AttiK22/Khome` (fatto, push); Play rimandato a dopo la
  partita IVA e il passaggio dell'account a «organizzazione» (niente 12 tester, se Google lo conferma per un account
  convertito: non è scritto da nessuna parte); intanto **APK sul sito con codice Downloader, coi loghi ufficiali dentro**.
- Fatto e provato: build `site` (CLAUDE.md, «APK del sito»), aggiornamento automatico provato tutto sull'emulatore
  (avviso da solo, download, controllo, permesso e ripresa, conferma di sistema, Khome che si riapre da sola, riga
  «Aggiornamenti»), `scripts/site/publish.py` (prova a vuoto verde; rifiuta un APK di prova). Corretti strada facendo:
  ripresa dopo il permesso (onResume), file già scaricato ricontrollato, riapertura dopo l'aggiornamento.
- Pagine in bozza (rami a parte, non online): kiptv.app/khome (prodotto, Downloader, Play «presto», domande, privacy,
  nota sui marchi; IT+EN, le altre 21 lingue dopo il sì sui testi) e scheda «APP 002» su akode.dev (IT+EN).
- Codice Downloader **9498040** (registrato dall'utente il 29/11, verificato: porta a `kiptv.app/khome/download`), già
  nella bozza della pagina. Foto delle due pagine mandate all'utente il 29/11 sera.
- **Da fare per uscire**: sì dell'utente sulle pagine; 21 lingue della pagina; unire i
  rami dei due siti; `scripts/site/publish.py --publish`; `sitemap.xml` del sito. Philips: per provare l'APK vero va
  disinstallata la Khome di sviluppo (chiedere).

### 29/11 pomeriggio: loghi ufficiali dei dispositivi, componente «Khome Loghi» fuori dal Play

- Richiesta dell'utente: i loghi ufficiali sugli ingressi (PS5, Xbox Series X, Fire Stick, Mi Box, onn, Google TV
  Streamer, Apple TV…). Ricordata la scelta del mattino («mai loghi dentro Khome», account Play di KIPTV) e che
  Microsoft, Nintendo e Amazon hanno fatto togliere i loro loghi da Simple Icons: **scelta dell'utente = loghi solo
  fuori dal Play**, in un'app a parte (`com.kiptv.home.logos`, modulo `logos/`), come i pacchetti di Projectivy.
  Regole in `CLAUDE.md`, «Loghi dei dispositivi».
- 29 loghi (Simple Icons 16.39.0 e 12.0.0, Wikimedia Commons; `logos/art/SOURCES.md`), un solo contorno bianco
  ciascuno, 86 KB in tutto. Marche riconosciute dal nome che la TV dà al dispositivo (`Devices.brand`): il prodotto
  prima della marca («apple tv» prima di «apple»), la marca prima del tipo («Sony Blu-ray» = Sony).
- Provato sull'emulatore (versione di sviluppo con 11 dispositivi finti): senza componente = disegni di prima;
  installato il componente le tessere passano ai loghi da sole, senza riavviare; tolto, tornano i disegni;
  «Loghi dei dispositivi» Sì/No e «Aggiungi ›» con la pagina; pannello Ingressi coi loghi (riga a fuoco: logo
  nero); Vetro e Carta. **Sulla Philips vera** (versione definitiva + componente, Khome resta la Home): PlayStation
  5, Apple TV e Fire TV della dock coi loghi ufficiali.
- Da fare al lancio: pagina `akode.dev/khome-logos` (era `kiptv.app/khome-logos`) (+ codice Downloader) col componente firmato con la chiave di
  caricamento di KIPTV, e la sua impronta in `DeviceLogos.TRUSTED_SIGNERS`. Mai nella scheda Play.

### 29/11 sera: tessere personalizzate per le app famose, fase 1 (scelta con l'utente, niente disegnato)

- Richiesta dell'utente: tessere nostre per le app più popolari, come ChillHub e Projectivy. **Fase 1 = scegliere**;
  si disegna solo dopo il suo sì (fase 2: Vetro e Carta, preparate da `BannerStore`, sorgenti + script).
- Guardato: elenco delle app della Philips (solo lettura), banner veri estratti dai pacchetti copiati dalla TV e
  ridisegnati come fa `BannerStore` oggi (copia controllata contro le tessere vere dell'emulatore: identica).
  Materiale, script e foto in `~/KIPTV-lab/khome-notes/tessere-fase1/` (`philips.png`, `chillhub.png`).
- ChillHub (installato da Play) ridisegna **solo 7 app di Google**; Projectivy non ne ha nessuna dentro l'app (i
  pacchetti di icone per TV sono fuori dal Play). Regole Play e dei marchi: `tessere-fase1/REGOLE-MARCHI.md`.
- Tessere di oggi brutte: le bianche di Google (YouTube, YouTube Music, Play Store, Play Giochi), TiviMate (scritta
  tagliata ai bordi), le app da telefono senza banner (icona piccola in un quadrato: Surfshark), le app della TV
  (Live TV, lettore). Le grandi dello streaming hanno banner ufficiali già buoni.
- Non viste: le app popolari che non sono né sulla Philips né sull'emulatore (Disney+, NOW, DAZN, RaiPlay…):
  scaricare i loro pacchetti con `apkeep` è stato bloccato dal controllo dei permessi, serve il sì dell'utente.
- **Scelta dell'utente (29/11 pomeriggio): A per tutte + tessere nostre per le app della TV.** Impostazioni in
  Carta con l'icona di Google TV; in Vetro l'icona di Apple non si può copiare: resta la nostra in stile Apple TV.

**Fase 2 fatta il 29/11** (regole in `CLAUDE.md`, «Tessere delle app»):
- **A, automatica per tutte le app** (`BannerStore`): un banner con la scritta fino ai bordi su un fondo piatto
  (TiviMate, YouTube Music) viene rimpicciolito sul suo stesso fondo (margini misurati: sotto il 10% ai lati);
  un'app da telefono mostra la sua icona grande sul suo colore (icona moderna: il suo fondo riempie la tessera);
  un «banner» quadrato non viene più tagliato. KIPTV e Khome restano come sono. Nessuna immagine di marchi
  dentro Khome: tutto viene dall'app stessa.
- **Tessere della TV** (`SystemApps` + `SystemArt`): TV/antenna, lettore multimediale, foto, aiuto, browser, file,
  riconosciute dal lavoro che fanno (intent di sistema) più un elenco corto di app note (Philips/MediaTek,
  Xiaomi). Vetro: un colore per lavoro + icona nostra in rilievo (nuove in `KhGlyphs`: AntennaTv, Help, Globe);
  Carta: icone di Google (Material Symbols, Apache 2.0, `scripts/material/` → `make_material_glyphs.py`, licenza
  in `assets/licenses/`). Anche il Top Shelf (icona grande) e le cartelle. Impostazioni in Carta: ingranaggio di Google.
- **Provato su emulatore** con app finte che portano i banner veri della Philips (`~/KIPTV-lab/khome-notes/
  tessere-fase1/realart/`, fuori dal repo: immagini di altri) e `--es fakeSystem`: Vetro e Carta, griglia, Top
  Shelf, 0 fotogrammi da fermi, 27 lingue a posto. Foto prima/dopo in `tessere-fase1/prima-dopo.png`.
- **Philips**: installata la versione definitiva il 29/11 alle 14:40 mentre era sul salvaschermo (nessun tasto).
  Lì verranno riconosciute Live TV, il lettore multimediale e Help. **Da guardare con l'utente.**
- Non viste: le app popolari che non sono né sulla Philips né sull'emulatore (Disney+, DAZN, RaiPlay…): la A le
  sistema da sola se servono margini; per vederle serve scaricarne i pacchetti (apkeep, sì dell'utente).

### 29/11 pomeriggio: vetro «liquido» (Android 13+)

- Richiesta dell'utente: il vetro sembrava solo una sfocatura. Studiati AndroidLiquidGlass di Kyant (libreria
  `io.github.kyant0:backdrop`, Apache 2.0: lente solo da Android 13, sfocatura da 12, ridisegna lo sfondo vivo) e
  Prismal (OpenGL, formule pubblicate: profilo ad arco di cerchio, Snell, Fresnel). **Nessuna libreria aggiunta**:
  Khome scrive il suo programma per la scheda grafica (`design/LiquidGlass.kt`, AGSL) sulla stessa foto dello
  schermo di sempre, così niente lavoro a ogni fotogramma e le TV fino ad Android 12 restano col vetro di prima.
- Cosa cambia: poca sfocatura (la foto per la lente è a 1/3 dello schermo, sfocata di 2 punti, invece di 1/6
  sfocata di 6), una fascia lungo il bordo che piega come una goccia ciò che c'è appena fuori, una leggera
  scomposizione dei colori dove piega di più, una linea di luce sul bordo in alto a sinistra e una più debole in
  basso a destra, un velo scuro al centro per leggere le scritte. Vale per menu, centro di controllo, pannelli.
  La dock resta com'era (dietro ha solo lo sfondo liscio: la lente non avrebbe niente da piegare).
- Provato su emulatore: stesso costo del vetro di prima all'apertura del centro di controllo, 0 fotogrammi da fermo.
  Interruttore `lab "liquid"` nella versione lab per il confronto. **Da misurare sulla Philips** (Android 14: lì è
  acceso) quando l'utente non la usa.

### 29/11 primo pomeriggio: codice Downloader

- Richiesta dell'utente (visto in ChillHub): il campo per il codice di Downloader in alto a destra; ma niente
  schermata dedicata, **solo un campo da riempire**. Fatto: un pulsantino rotondo accanto all'ora; OK apre un
  piccolo riquadro con il campo (solo numeri, esempio «Es. 6562468 (KIPTV)»), «Apri» passa il codice a Downloader.
- Come funziona (letto su ChillHub e su Downloader della Philips, 2.0.4): Downloader accetta l'indirizzo
  `downloader://<codice>` (lo dichiara nel suo manifest, ChillHub usa proprio quello); di riserva
  `https://aftv.news/<codice>`. Il codice di KIPTV porta a kiptv.app/fire (verificato: 301 verso go.aftvnews.com).
  Khome non scarica e non installa nulla da sé (`system/DownloaderCodes.kt`).
- Senza Downloader: al posto del campo «Installa Downloader» (Google Play); senza Google Play, dice di cercarlo
  nello store della TV.
- Provato su emulatore: Downloader vero non gira lì (solo 32 bit); provato con una finta Downloader
  (`lab/probe/dlstub`, stesso nome di pacchetto, mostra cosa riceve: `downloader://6562468`), il caso «manca»
  apre la pagina di Play, il codice troppo corto avvisa. Installato sulla Philips il 29/11, non provato lì.

### 29/11 mezzogiorno: «Sposta» fra griglia e dock, dispositivi da soli nella Home

- Segnalato dall'utente: con «Sposta» un'app della griglia non saliva nella dock (serviva «Aggiungi alla dock»).
  Ora, come su Apple TV, su dalla prima fila della griglia entra nella dock sopra dov'era (dock piena: la sua ultima
  app scende all'inizio della griglia) e giù dalla dock entra nella griglia sotto dov'era (la dock resta più corta,
  mai vuota; l'invito a installare KIPTV resta nella dock). Alla conferma l'ordine nuovo resta a schermo finché il
  salvataggio non torna (prima la tessera saltava indietro e il cursore finiva sull'orologio); il cursore che
  passa su un'altra tessera durante lo spostamento non cambia più il Top Shelf; la scritta di aiuto sta in alto
  mentre l'app è nella dock (prima copriva la dock).
- Scelta dell'utente: **i dispositivi riconosciuti dalla TV (HDMI-CEC) compaiono da soli** in fondo alla griglia;
  «Togli dalla Home» li toglie e se lo ricorda (`PrefsData.inputsOff`); OK tenuto nel pannello Ingressi li rimette.
  Le porte senza dispositivo («HDMI 3») restano fuori finché non le metti tu.
- Provato su emulatore (versione di sviluppo con dispositivi finti e versione vera): su/giù fra griglia e dock,
  dock piena, conferma e annullamento, salvataggio, togli/rimetti dopo un riavvio, 0 fotogrammi da fermi.

### 29/11 mattina: «Rinomina» e i dispositivi HDMI riconosciuti

Scelte dell'utente (29/11): «Rinomina» sì; blocco delle app col PIN **no**. Domanda: chi riconosce PS5, Apple TV,
Fire Stick? → **la TV, tramite HDMI-CEC**: il dispositivo manda il suo nome (max 14 caratteri: sulla Philips il
27/11 «Amazon Fire T», «PlayStation 5», «Apple TV»), la TV lo mette come ingresso «figlio» della porta, Khome
lo legge. Un'app non può cambiare quel nome per tutta la TV (il nome personalizzato di Android sta nelle
impostazioni protette: serve un permesso che un'app normale non ha); Khome legge comunque il nome personalizzato
se la TV ne ha uno. Il nome di un'app, nessun launcher può cambiarlo fuori da sé.
- **Rinomina** nel menu di app e dispositivi (cartelle già c'era): solo in Khome, con «Nome originale» per tornare
  indietro; l'elenco segue il nuovo nome e il cursore resta sull'app. Salvato in `PrefsData.names`.
- **Dispositivi** (`system/Devices.kt`): dal nome della TV il tipo (console, box, chiavetta, decoder, lettore di
  dischi, computer, soundbar, porta) e un tono scuro per i più famosi (PlayStation blu, Xbox verde, Nintendo rosso,
  Fire TV ambra, Apple TV grafite, SHIELD verde scuro, Roku viola, Chromecast blu). Nomi tagliati da CEC rimessi
  interi («Amazon Fire T» → «Fire TV», «Nintendo Switc» → «Nintendo Switch»). Tessera = disegno nostro del tipo +
  nome; **niente loghi dei marchi** (sono dei proprietari, Play li rifiuta). Anche il pannello Ingressi usa il
  disegno del tipo. Una tessera rinominata tiene il disegno del dispositivo vero.
- Già c'era (29/11 notte): mettere un ingresso nella Home/dock/cartelle come un'app (OK tenuto nel pannello Ingressi).
- Prova su emulatore: versione di sviluppo con `--es fakeInputs "PlayStation 5,Amazon Fire T,…"` (dispositivi
  finti, solo nelle versioni di sviluppo). Rinomina dispositivo e app, nome originale, Vetro e Carta, 0 fotogrammi
  da fermi. **Da vedere sulla Philips**: i dispositivi veri.

### Notte del 28-29/11: tema Carta (stile Google) e opzioni prese da Projectivy

Richiesta dell'utente (28/11 sera): un tema «più Google», Material invece del vetro, senza cambiare disposizione
né logica; quello di Apple resta il predefinito e si chiama **Vetro**; via la scelta del colore, resta lo
sfondo; valutare opzioni utili guardando Projectivy, niente regolazioni futili.
- **Tema Carta**: misurato sulle Impostazioni di Google TV (emulatore Google TV usa-e-getta; la sua Home lì
  resta sulla richiesta di accesso). Superfici piene e tonali, fuoco = pillola #E4F3FF col testo scuro, tessere
  con un bordo chiaro attorno (niente riflessi), icone dei menu in un disco blu #004A77, sfondo pieno #0B141A o,
  con «Dinamico», un tono scurissimo e spento del colore dell'app. Un punto solo: `design/Look.kt`.
- **Via la scelta del colore**; sfondo: Dinamico / Semplice / Nero.
- **Opzioni nuove** (valutazione completa in `PROJECTIVY-NOTES.md`): «Nomi delle app» (solo quella selezionata
  / sempre); «All'accensione» (un'app si apre all'avvio e al risveglio della TV; il tasto Home riporta alla
  Home); **ingressi della TV come tessere** (OK tenuto su un ingresso nel pannello Ingressi: va nella Home come
  un'app, con dock, cartelle, «Sposta», «All'accensione»; dal suo menu «Togli dalla Home»).
- Projectivy **non installato**: niente account Google sugli emulatori, SourceForge con verifica anti-robot, e il
  download con apkeep dentro l'emulatore negato dal sistema di permessi (non aggirato). Valutato da fonti pubbliche.
- Corretto per strada: «Nascondi»/«Togli dalla Home» ora passano il cursore alla tessera vicina (prima andava lontano).
- **Provato su emulatore**: due temi su Home, griglia, menu e pannello laterale, cartelle, centro di controllo,
  impostazioni; arabo; TalkBack sul pannello «Sposta in…»; «All'accensione» al risveglio (due volte) e al
  riavvio; ingressi con un sintonizzatore finto (`lab/probe/feeder`, `LabInput`). 0 fotogrammi da fermi in tutti
  e due i temi. Durata: Carta 120 giri, Vetro 60 giri, 0 errori. **Android 9 poca memoria: Carta 9 ms a
  fotogramma, Vetro 12-17** (Carta pesa meno).
- **Memoria**: avvio pulito 52-58 MB; cambiando tema più volte sull'emulatore arriva a ~100-110 MB, ma è cache del
  disegno che il sistema si riprende (alla richiesta di liberare memoria è scesa a 70). Da misurare sulla Philips.
- **Non provato**: tutto sulla Philips (spenta); tessere di ingressi HDMI veri (l'emulatore non ne ha: provato
  il sintonizzatore, l'apertura degli HDMI è la stessa del pannello Ingressi, già provata sulla Philips il 27/11).

### 28/11 pomeriggio-sera: velocità sulla Philips, Impostazioni, cartelle, Spegni e timer, salvaschermo

Scelte dell'utente (28/11): una sola tessera «Impostazioni» come Apple TV; la scritta «Mostra qui i contenuti delle
tue app» resta sotto ogni app senza contenuti (deve invogliare); timer di spegnimento e «Spegni» (stesso servizio);
cartelle come Apple TV; salvaschermo nostro **senza toccare quello della TV**; icone personalizzate per le app
famose: idea per dopo, non urgente.
- **Velocità** (misurata sulla Philips, Home vera, stesse condizioni): la versione del 28/11 notte faceva 97 ms a
  fotogramma nelle frecce contro i 47 di quella del 27/11; scheda grafica 16 ms contro 5-6. Misurato effetto per
  effetto con la versione `lab`: sfondo e sua sfumatura fra app ~4,5 ms, vetro della dock (sfumatura, bordo,
  ombra) ~6 ms, angoli e bordino delle tessere ~3 ms. Rifatti come immagini preparate (CLAUDE.md, Prestazioni):
  **52 ms a fotogramma, scheda grafica 7 ms, 32-34 MB, 0 fotogrammi da ferma**, aspetto identico.
- **Impostazioni**: tessera grigia con l'ingranaggio di KIPTV in metallo, prima della griglia (la tessera delle
  impostazioni di Android non compare più); la pagina si chiama «Impostazioni», prima riga «Impostazioni della TV».
  In dock mostra l'ingranaggio grande nel Top Shelf.
- **Cartelle** (riferimento in `APPLETV-REFERENCE.md`, foto `lab/ref/appletv/f/`): menu «Sposta in… ›» con
  pannellino laterale (Nuova cartella, le cartelle, Schermata Home), la cartella prende il posto dell'app e si
  apre; tessera di vetro con le mini-app 3×3; aperta = pannello di vetro sulla Home sfocata, nome in capsula in
  alto (su + OK = rinomina con la tastiera della TV); menu della cartella: Apri, Sposta, Rinomina, Elimina
  cartella (le app tornano al suo posto). Nome iniziale dalla categoria dell'app (Giochi, Video, Musica…) o
  «Cartella». Provato su emulatore, anche in arabo.
- **Spegni e timer**: nel centro di controllo «Spegni» è la tessera grande (come Apple TV); «Timer di spegnimento»
  apre 2 ore / 1 ora / 30 / 15 minuti, la capsula mostra «Spegnimento tra N min», un avviso un minuto prima,
  sopravvive a un riavvio di Khome, si annulla se la TV si spegne in altro modo. Lo fa il servizio di
  accessibilità (standby di sistema). Dove Khome è la Home senza servizio (la Philips) «Spegni» spiega e chiede
  di accenderlo. Testi del servizio e note per Play aggiornati (`play/PLAY-NOTES.md`): **dichiarazione da rifare**.
- **Salvaschermo**: `KHomeDream`, compare fra i salvaschermo della TV e si usa solo se lo sceglie l'utente;
  immagini larghe del Top Shelf a tutto schermo, che si avvicinano piano e sfumano, titolo e app in basso, ora
  in alto (le scritte cambiano lato a ogni immagine); senza immagini, lo sfondo di Apple TV con l'ora. Pagina
  «Salvaschermo» nelle impostazioni con «Anteprima».
- Testi nuovi in 27 lingue (`i18n_build.py --check` verde).
- **Non provato**: «Spegni» e timer sulla Philips (lì il servizio è spento: accenderlo è una scelta dell'utente);
  il salvaschermo scelto davvero nelle impostazioni della Philips; la tastiera per rinominare sulla Philips.

### Aspetto rifatto in stile Apple TV (27/11 notte)

L'utente, vista la prima versione: «a livello di design non somiglia minimamente a Apple TV, né la home né i
menu». Rifatto lo stesso giorno (regole in `CLAUDE.md`, "Aspetto"):
- Home: Top Shelf a tutto schermo (una cosa alla volta, pulsante Riprendi/Riproduci/Guarda, pallini), dock =
  prima riga di una griglia uniforme a 5, sfondo coi colori dell'app sotto il cursore, capsula dell'ora.
- Centro di controllo laterale (tessere + app recenti con immagini), ingressi e notifiche nello stesso pannello.
- Menu dell'app accanto alla tessera. Impostazioni a due metà con elenco di righe. Guida iniziale centrata.
- La dock ora tiene **5 app** (prima fino a 10): quelle in più aprono la griglia.
- Provato su emulatore: inglese e arabo, locandine e immagini larghe, "Sposta", menu, pagine, lettore di
  schermo (col lettore acceso lo scaffale mostra due pulsanti precedente/successivo, perché TalkBack non
  lascia arrivare sinistra/destra all'app). Versione definitiva: avvio 0,27 s, 0 fotogrammi a riposo, 45 MB.
- **Installata sulla Philips il 27/11 alle 22:55** (era sul salvaschermo; Khome è rimasta la Home).
  **Da vedere con l'utente**: è il suo giudizio sull'aspetto che conta; sulla Philips non ho misurato il nuovo
  aspetto (scheda grafica debole: immagine a tutto schermo + sfondo sono due strati in più di prima).

### Aspetto misurato su Apple TV (notte del 28/11)

L'utente, vista la seconda versione: «meglio di prima ma l'esperienza non è ancora come Apple TV. Informati
bene su come è fatta la Home di Apple TV… curato nei minimi dettagli, dalla UI alle animazioni alle
sfumature, liquid glass, dock». Fatto in una notte di lavoro da solo:

- **Studio sulla cosa vera**: Home di tvOS 27 sul simulatore, comandata con un telecomando XCUITest
  (`~/KIPTV-lab/khome-notes/atv-drive.sh`), fotografata e filmata. Misure, colori e tempi in
  `APPLETV-REFERENCE.md`. Da lì l'elenco delle differenze, che è quello che è stato rifatto.
- **Rifatto** (dettaglio in `CLAUDE.md`, "Aspetto"): dock di vetro, griglia a 6, Top Shelf a sezioni con schede
  (com'è KIPTV su Apple TV), fuoco con ombra e riflesso, pagina che si muove come su tvOS, sfondo coi colori
  misurati, centro di controllo a tessere di vetro, menu di vetro con riga a capsula bianca, impostazioni con
  righe e tessera grande, apertura delle app, ritorno alla Home, "Sposta" col tremolio, suoni di sistema.
- **La dock torna a 6 app**; con meno di 6 è centrata.
- **Provato su emulatore Android TV 16**: 0 fotogrammi a riposo in ogni stato (Home, scheda a fuoco, griglia,
  menu aperto, centro di controllo aperto); arabo specchiato; lettore di schermo: un tasto = un passo, anche
  fra le schede dello shelf (i due pulsanti ‹ › di prima non servono più: tolti); avvio 0,20-0,24 s.
- **Memoria**: su questo emulatore la versione nuova e quella del 27/11 misurano uguale (43-63 MB, molto
  rumore: la versione di ieri oggi dà 43-55). Corretto per strada un vero spreco: le dissolvenze fatte con
  livelli tenevano 24 MB di buffer in memoria grafica. La misura che conta è sulla Philips.
- **Prova di durata sulla versione nuova** (Home tramite il servizio, `lab/logs/soak-1128-aspetto.log`): 120 giri
  in 11,5 minuti, **Home fallito 0 volte, processo mai morto, 0 crash, 0 blocchi, memoria 52-57 MB senza
  crescita**; 3 minuti a riposo: 5 fotogrammi (l'orologio), 0,27 s di processore.
- **Come su Apple TV anche nei tasti**: Indietro sulla Home riporta alla prima app della dock (durante "Sposta"
  annulla lo spostamento); Home tenuto apre il centro di controllo; primo avvio da zero provato (guida, dock
  predefinita di 6).
- **Android 9 con poca memoria** (emulatore `KIPTV_LowRAM_A9`, 1,4 GB, avviato in sola lettura): si avvia, dock,
  griglia, menu di vetro e fotografia dello schermo funzionano; **34 MB**, 0 fotogrammi a riposo, 21 ms a
  fotogramma in navigazione; avvio a freddo 1,8 s, **uguale alla versione del 27/11 sullo stesso emulatore**
  (lì è lento l'emulatore). Seconda prova di durata sulla versione definitiva: 60 giri, 0 errori, 54-55 MB.
- **Non fatto / non verificato**: la Philips (spenta); le animazioni di finestra (`res/anim`) che l'emulatore
  Android 16 ignora; l'idea "Spegni" nel centro di controllo (si può fare col servizio di accessibilità, ma
  è una scelta di prodotto e una dichiarazione in più su Play: da chiedere all'utente).
