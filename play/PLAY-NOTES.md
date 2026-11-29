# KHome su Google Play — cosa serve per pubblicarla

Preparato il 27/11/2026. Nulla di questo è stato fatto su Play Console: sono i materiali e le risposte pronte.

## Prima di creare l'app su Play

- **Firma: scegliere "Usa la stessa chiave di un'altra app" e indicare KIPTV** (`com.kiptv.tv`). Il canale
  diretto fra le due app riconosce la firma di KIPTV su Play e quella dei suoi APK: con una chiave nuova per
  KHome andrebbero aggiunte le sue impronte in KIPTV (`KHOME_CERTIFICATES`) e in KHome (`TrustedApps`).
- **ID dell'app `com.kiptv.home`**: dopo il primo invio non si cambia più.
- App **gratuita**, senza acquisti, senza pubblicità, senza account.
- Categoria: Strumenti. Dispositivi: solo TV (banner in `mipmap-xhdpi` 320x180, già a norma).

## Dichiarazione del servizio di accessibilità (modulo "Autorizzazioni" di Play Console)

- **L'app è uno strumento di accessibilità?** No (`isAccessibilityTool` non è dichiarato).
- **A cosa serve** (testo per il modulo, in inglese):
  > KHome is a home-screen (launcher) app for Android TV and Google TV. On these devices the system keeps
  > the remote's Home button for the pre-installed launcher even after the user picks another default Home
  > app. KHome's accessibility service does two deterministic things: when the user presses the Home button,
  > or when the pre-installed launcher comes to the foreground, it opens KHome instead; and when the user
  > chooses "Power off" or a sleep timer in KHome's control centre, it puts the TV into standby
  > (GLOBAL_ACTION_LOCK_SCREEN, the only global action it ever performs, and only on that request). It cannot
  > read screen content (canRetrieveWindowContent=false), it receives window events only from the
  > pre-installed launcher's package, it performs no gestures, and it collects, stores and transmits no data. The service is optional and off by default: the user turns it on after an
  > in-app explanation and explicit consent, and can turn it off in one step from KHome's settings
  > ("Go back to the original Home"), which restores the pre-installed launcher.
- **Video richiesto dal modulo** (da registrare sulla TV o sull'emulatore, ~1 minuto), in quest'ordine:
  1. primo avvio: pagina "Fai di KHome la tua Home" → "Continua";
  2. pagina "Ancora un passaggio" con cosa fa e cosa non fa il servizio → "Accetto, apri le impostazioni";
  3. schermata di sistema, accensione del servizio "KHome", avviso standard → OK;
  4. ritorno automatico in KHome ("KHome è la tua Home");
  5. da un'altra app, tasto Home → si apre KHome;
  6. Impostazioni di KHome → "Torna alla Home originale" → torna la Home di sistema;
  7. il rifiuto: nella pagina del punto 2, "Annulla" → KHome resta un'app normale.
  8. (dal 28/11/2026) centro di controllo → "Spegni" → la TV va in standby; centro di controllo → "Timer di
     spegnimento" → 15 minuti (nel video basta mostrare la scelta e la capsula "Spegnimento tra 15 min").
     Dove KHome è la Home senza il servizio: "Spegni" mostra prima la spiegazione e il consenso.
- La spiegazione **dentro l'app** c'è (pagina del punto 2, in 27 lingue): Play non accetta come spiegazione
  il solo testo di descrizione del servizio.
- ⚠️ Ogni modifica a cosa fa il servizio (`res/xml/home_key_service.xml`, `HomeKeyService.kt`) = nuova
  dichiarazione.

## Altre dichiarazioni

- **`QUERY_ALL_PACKAGES`**: uso consentito "launcher" — lo scopo principale dell'app è elencare e avviare le
  altre app installate.
- **`READ_TV_LISTINGS`** (permesso chiesto all'utente): mostrare nel Top Shelf i contenuti che le app
  pubblicano per la schermata Home della TV. Solo lettura, nulla esce dal dispositivo.
- **Accesso alle notifiche** (facoltativo, concesso a mano): mostrarle nel pannello di KHome. Non vengono
  salvate né inviate.
- **Accesso ai dati di utilizzo** (`PACKAGE_USAGE_STATS`, facoltativo, concesso a mano dalla schermata di
  sistema; aggiunto il 27/11/2026): mostrare nel pannello rapido le app usate per ultime su tutta la TV.
  Letto solo quando il pannello si apre; nulla viene salvato né inviato. La spiegazione dentro l'app c'è
  (Impostazioni di KHome › App recenti), prima della schermata di sistema.
- **Scheda "Installa KIPTV"**: è l'invito a un'altra nostra app (apre la sua pagina su Google Play). Compare
  solo se KIPTV non è installata, si nasconde dal suo menu. Da dire nella scheda se Play chiede della
  promozione di altre app.
- **`INTERNET`**: scaricare le immagini delle schede che le app pubblicano come indirizzi web. KHome non ha
  server e non invia dati.
- **`REQUEST_DELETE_PACKAGES`**: aprire la finestra di sistema "Disinstalla" dal menu di un'app.
- **Sicurezza dei dati**: nessun dato raccolto, nessun dato condiviso.

## Testi della scheda (bozza, IT e EN; da portare nelle altre lingue al momento dell'invio)

**Nome**: KHome

**Descrizione breve (IT)**: Una Home pulita e veloce per la tua TV: le tue app, i tuoi contenuti, niente altro.
**Short description (EN)**: A clean, fast Home for your TV: your apps, your content, nothing else.

**Descrizione (IT)**:
KHome è una schermata Home per Android TV e Google TV, pensata per essere veloce anche sulle TV meno potenti.

- Le tue app preferite sempre in primo piano, nell'ordine che vuoi tu.
- In alto, i contenuti dell'app selezionata: i film e le serie da riprendere, le novità.
- Tutte le app, anche quelle installate a mano: spostale, nascondile, disinstallale.
- Ingressi HDMI, notifiche e impostazioni della TV a portata di telecomando.
- 12 colori e sfondo a scelta, 27 lingue.
- Niente pubblicità, niente account, nessun dato raccolto.

Con KIPTV, KHome mostra direttamente "Continua a guardare" e riprende il film con un tasto.

Puoi tornare alla Home originale della TV in qualunque momento dalle impostazioni di KHome.

Per aprirsi con il tasto Home del telecomando, su molte TV KHome usa un servizio di accessibilità facoltativo: serve solo a riconoscere il tasto Home e a mettere la TV in standby quando lo chiedi tu (Spegni, timer di spegnimento); non legge lo schermo e non raccoglie dati.

**Description (EN)**:
KHome is a Home screen for Android TV and Google TV, built to be fast even on less powerful TVs.

- Your favourite apps always up front, in the order you choose.
- At the top, what the selected app has for you: films and series to resume, what is new.
- Every app, including the ones you installed yourself: move them, hide them, uninstall them.
- HDMI inputs, notifications and the TV's settings within reach of the remote.
- 12 colours and a background of your choice, 27 languages.
- No ads, no account, no data collected.

With KIPTV, KHome shows "Continue watching" directly and resumes the film with one press.

You can go back to the TV's original Home at any time from KHome's settings.

To open with the remote's Home button, on many TVs KHome uses an optional accessibility service: it only recognises the Home button and puts the TV into standby when you ask (Power off, sleep timer); it does not read the screen and it collects no data.

## Cose da sapere

- Sulle TV dove la Home di Google non c'è o è spenta, KHome diventa la Home con la sola scelta di sistema,
  senza servizio.
- L'APK fuori dal Play: su Google TV 14 il servizio non si accende per le app installate a mano (blocco di
  Android). Per i clienti normali la strada è il Play Store.
- Screenshot della scheda: da fare con contenuti dimostrativi (non locandine vere), come per KIPTV.
