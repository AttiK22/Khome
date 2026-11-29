# Projectivy Launcher: cosa c'è e cosa vale per Khome

Projectivy (com.spocky.projengmenu, sviluppatore «Spocky») è il launcher alternativo più usato su Android TV.
Gratis, con un Premium a pagamento una tantum.

**Provato il 29/11/2026 sull'emulatore `KHome_ATV`** (versione 4.74, installata dall'utente): presentazione
iniziale, Home, pannello di un'app, tutte le sezioni delle impostazioni. Elenco completo delle opzioni letto dai
testi dell'app stessa. Foto in `lab/ref/projectivy/`. (La sera prima, senza l'app, avevo usato solo fonti pubbliche.)

## Com'è fatta
- **Home**: righe orizzontali per categorie («App TV», «App per telefono», …), con il titolo della riga a
  sinistra; sfondo a tutto schermo con foto prese da Wikimedia (cambiano da sole) o il programma a fuoco.
  In alto a destra: notifiche, ingranaggio, ora. Niente Top Shelf alla Apple TV, niente dock.
- **Pannello di un'app** (OK tenuto): un pannello laterale lungo, che scorre: Impostazioni app, Apri,
  Disinstalla, **Avvia all'accensione**, **Aggiungi al controllo genitori**; Aspetto: **Titolo (rinomina)**,
  **Cambia icona** (Premium), Ritaglia per riempire; Visibilità: Riordina, Nascondi, **Aggiungi a… / Sposta in…**
  (una categoria).
- **Impostazioni**: Tutte le app, Modifica categorie, Modifica canali, Impostazioni di Projectivy, Impostazioni
  Android, Profili di visualizzazione, Installa app di terze parti, Servizio di accessibilità, Informazioni.
  Le impostazioni di Projectivy: Generale, Aspetto, Alimentazione, Controllo genitori, Telecomando, Servizio di
  accessibilità, Profili di visualizzazione, Gestisci impostazioni (backup), Premium.
- **Aspetto** è enorme: categorie/canali (margini, spaziature, opacità delle righe, posizione fissa…), schede
  (angoli, misura, spaziatura, effetto del fuoco, bagliore, animazione, ripple, proporzioni, colore, pacchetto
  icone), sfondo (fonti, formato, ombre, transizioni, video, colori dinamici), barra di stato (icone, orologio,
  formato, colori), intestazioni laterali, modalità inattiva, font (lista, grassetto, corsivo, misura), temi
  (4 preimpostati: «Projectivy: Legacy», «Forbidden Fruit» = stile Apple TV, «Journey», «One Line…»), colore di
  risalto. **Quasi tutto regolazioni al millimetro.**
- Molte funzioni chiedono il servizio di accessibilità o la TV sbloccata (root): lo dice una legenda a icone.

## Cosa ne facciamo

| Projectivy | Khome | Decisione |
|---|---|---|
| Riordina, Nascondi, categorie | Sposta, Nascondi, cartelle (come Apple TV) | Già coperto |
| Avvia all'accensione (+ al risveglio, ritardo) | «All'accensione» (29/11): app o ingresso, all'avvio e al risveglio | Già coperto |
| Ingressi HDMI come scorciatoie | Ingressi come tessere (29/11) | Già coperto |
| Impostazioni Android dalla Home | Tessera «Impostazioni», prima riga | Già coperto |
| Nomi sotto le schede | «Nomi delle app» (29/11) | Già coperto |
| Spegnimento quando inattiva, azione all'inattività | Timer di spegnimento + salvaschermo | Coperto in modo più semplice |
| Rinomina un'app («Titolo» nel pannello) | «Rinomina» per app e dispositivi (29/11) | **Fatto** (scelta dell'utente) |
| **Cambia icona** (immagine propria, Premium) | — | Idea dell'utente per dopo: «icone nostre per le app famose». Si può fare senza scegliere file |
| Controllo genitori per app (codice fatto di frecce/numeri, fasce orarie, 15 min senza richiedere) | — | **No** (scelta dell'utente del 29/11) |
| Backup / ripristino delle impostazioni | — | No per ora: poche scelte |
| Margini, spaziature, misure, font, bagliore, opacità… | — | **No**: regolazioni al millimetro (richiesta dell'utente) |
| Sfondi da internet / da file / video | Dinamico, Semplice, Nero | No: lo sfondo di Khome è parte dell'aspetto |
| Profili di visualizzazione, menu di servizio, 4K forzato, congela app, blocca aggiornamenti di Play, pattern di calibrazione, installa app di terze parti | — | No: root, modelli specifici, o rischiosi per l'utente medio |
| Telecomando dal telefono (QR), doppio Indietro = salvaschermo, doppio Menu = info | — | No: di nicchia |

## Il controllo genitori di Projectivy, visto da vicino
È un **codice fatto di frecce e numeri del telecomando** (non serve tastiera), applicato alle app scelte, con
opzioni: niente richiesta per 15 minuti dopo un codice giusto; protezione anche delle impostazioni del launcher;
solo in una fascia oraria. Ha lo stesso limite che temevo: protegge solo l'apertura **dal launcher**. Un'app si
apre lo stesso dalla ricerca vocale, dalle notifiche o dalle impostazioni di sistema.

## Primo avvio di Projectivy (da non copiare)
5 pagine di presentazione con illustrazioni, poi tre richieste di permesso una dopo l'altra (programmi TV,
notifiche, statistiche anonime). Il nostro primo avvio resta più corto.
