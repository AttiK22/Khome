# Riferimento: la Home vera di Apple TV (tvOS 27, simulatore) — misurata il 28/11/2026

Sorgente: simulatore Apple TV 4K tvOS 27 (`0B3BE056`), comandato con `~/KIPTV-lab/khome-notes/atv-drive.sh`
(telecomando XCUITest). Schermate native 3840×2160 in `lab/ref/appletv/*.png`, fotogrammi dei video a 30 fps in
`lab/ref/appletv/v1|v2|v3/` (fogli con `lab/tools/sheet.py`). **Misure in dp di Khome** = punti tvOS / 2
(schermo 960×540 dp). Le tessere di tvOS sono 5:3, quelle Android 16:9: stessa larghezza, altezza 70 invece di 74,5.

## Home
- **Dock**: contenitore di vetro unico attorno alla prima fila. x 26→934 (margine 26), alto 114 (con tessere 16:9: 109),
  raggio ≈ 33 (= raggio tessera 14 + rientro 19,5), rientro delle tessere 19,5 su tutti i lati.
  Vetro: riempimento chiaro ~7-9% sopra lo sfondo, bordo sottile più chiaro in alto (riflesso), ombra leggera.
  A riposo: cima del contenitore a y 392, fondo a 506; sotto spunta la fila dopo (cima tessere a 527).
- **Tessere**: 6 per fila, larghe 124,5, distanza 24,5 (passo 149), margine 45. Raggio 14. Nessuna etichetta nella dock.
- **Fuoco**: ingrandimento 1,225, ombra grande e morbida verso il basso, bordino chiaro sul bordo alto, niente cornice.
  Durata ~150-200 ms. Nella griglia sotto la tessera a fuoco compare il nome (14,5 sp, medio, bianco, centrato,
  ~7 dp sotto la tessera ingrandita); nomi lunghi scorrono. Pallino blu = app nuova.
- **Griglia**: prima fila sotto la dock a y 180 quando la dock è in cima (dock a y 30,5→144,5); passo delle file 130.
  Scorrimento minimo: la fila a fuoco resta fra y 180 e y 376 (la dock esce dall'alto dalla terza fila in poi).
  Dock → griglia: tutto sale in ~570 ms, rallentando, senza rimbalzo; il Top Shelf sfuma via (sfocato), la capsula
  dell'ora sparisce, lo sfondo si scurisce.
- **Top Shelf a sezioni** (quello di KIPTV su Apple TV): titolo della sezione grigio (~60% bianco), grassetto 21 sp,
  x 45, y ~62-80; schede 16:9 da 420×236 a y 90→326, distanza 30, raggio 13; barra di avanzamento DENTRO la scheda
  (rientro 20, a 9 dal fondo, spessa 2,5). Scheda a fuoco: ×1,05 + ombra + titolo sotto, centrato, 13 sp bianco.
  Le sezioni successive stanno in fila a destra, col loro titolo sopra. Scorrimento minimo per tenere la scheda a
  fuoco dentro i margini. Mentre carica: schede segnaposto scure con tre puntini.
- **Cambio di app a fuoco**: il vecchio contenuto sfuma (~150 ms), il nuovo entra sfumando e scivolando da destra
  (+30 dp → 0 in ~500 ms); lo sfondo sfuma insieme.
- **App senza contenuti**: Impostazioni = icona grande al centro su fondo quasi nero; app di terzi = marchio « tv»
  grigio tenue al centro.
- **Sfondo**: molto scuro e poco saturo: grigio-azzurro in alto (≈ #343a44) → grigio-marrone in basso (≈ #2b2a26),
  appena tinto dal contenuto. In griglia più scuro (≈ #0d0d0d con Impostazioni).
- **Capsula dell'ora**: in alto a destra, x 846→934, y 25,5→52,5 (alta 27), vetro; ora 13 sp grigio chiaro + avatar tondo.

## Menu di un'app (OK tenuto premuto)
Pannello di vetro accanto alla tessera (raggio ~18), sfoca ciò che ha dietro, bordo con riflesso. Righe alte 33,
testo 14,5 sp; riga a fuoco = capsula bianca piena con testo e icona neri, leggermente più grande del pannello;
le altre testo bianco senza fondo; azione distruttiva in rosso con icona. Il resto della Home si scurisce, la
capsula dell'ora sparisce. Voci tvOS: «Edit Home Screen», «Move to… ›», «Delete App».

## Centro di controllo (tasto TV tenuto premuto)
Non è un pannello pieno: è un gruppo di tessere di vetro in alto a destra, nate dalla capsula dell'ora (~150 ms).
In cima: ora a sinistra (grigia, ~20 sp), a destra icone tonde (quella scelta = cerchio bianco con icona nera).
Sotto: una tessera quadrata grande (Spegni) + capsule (rete, Non disturbare, Audio, Timer) + una fila di pulsanti
tondi. Vetro vero: sfoca e deforma lo sfondo, bordi che prendono i colori di ciò che c'è dietro. La Home dietro si
attenua (tessere ingrigite).

## Impostazioni
Titolo in alto al centro, grigio, grassetto ~26 sp (y 45). Metà sinistra: tessera grande arrotondata di vetro
(270×270) con l'icona, sotto la descrizione grigia centrata della riga a fuoco. Metà destra: elenco x 530→920,
righe alte 33 a passo 40, raggio ~12, fondo bianco 8%; riga a fuoco bianca piena con testo nero, un po' più
grande, con ombra. Valore grigio a destra + freccia. Intestazioni di gruppo in maiuscoletto grigio 12 sp.
Sfondo: stesso gradiente grigio-azzurro → marrone.

## Differenze di Khome (versione del 27/11 sera) → cosa rifare
1. Manca la dock di vetro (il segno più riconoscibile). 2. Tessere troppo grandi (5 per fila invece di 6).
3. Top Shelf «una scheda alla volta a tutto schermo» invece delle sezioni con schede (quello che KIPTV mostra
su Apple TV). 4. Sfondo troppo colorato. 5. Scorrimento: la dock deve salire in cima, lo shelf sfumare.
6. Fuoco: ingrandimento, ombra e riflesso; etichetta solo nella griglia. 7. Menu = pannello di vetro con riga
bianca a capsula. 8. Centro di controllo = tessere di vetro in alto a destra, non un pannello laterale pieno.
9. Impostazioni: righe più basse, titolo grigio, tessera grande a sinistra. 10. Animazioni: tempi qui sopra.

## Cartelle, timer, Impostazioni (28/11/2026 pomeriggio, foto in `lab/ref/appletv/f/`)

Misure in dp (1920 px = 960 dp). Il telecomando di prova ha anche `hold` (0,7 s): apre il menu; `long` (1,6 s)
manda invece l'app direttamente in «sposta» (trema e le frecce la muovono).
- **Menu di un'app** (`q0-q2`): «Edit Home Screen», «Move to… ›», «Delete App» (rosso). «Move to… ›» apre
  di lato un secondo pannello di vetro con «⊕ New Folder» (e le cartelle che ci sono).
- **Nuova cartella**: prende il posto dell'app, nome «Folder»; si apre subito con l'app dentro.
- **Tessera della cartella** (`t0`, `t3`): stessa misura delle app, vetro grigio chiaro traslucido (~#5C5C60 al
  70%), dentro le mini-immagini delle app in alto a sinistra (larghe ~1/4 della tessera, griglia 3×3), il nome
  sotto quando ha il fuoco, come un'app.
- **Cartella aperta** (`t1`, `t2`, `r2`): la Home sfocata molto e schiarita (grigio ~#555) dietro; pannello di
  vetro chiaro x 178→782, y 75→460, angoli ~30; dentro le tessere come nella griglia (4 per fila, margine 16,
  fila ogni 126), nome sotto quella a fuoco. Il nome della cartella è una capsula in alto al centro (y 15→65,
  testo grassetto ~24): grigio scuro di vetro, bianca col testo nero quando ha il fuoco (su = nome; OK = tastiera).
  Indietro chiude.
- **Timer di spegnimento** (`s0-s2`): nel centro di controllo è una capsula «Sleep Timer» con l'icona di un
  quadrante. OK: al posto delle tessere una colonna di 4 capsule larghe quanto il centro di controllo (2 Hours,
  1 Hour, 30 Minutes, 15 Minutes) con la stessa icona, quella a fuoco bianca.
- **Impostazioni** (`edit4`, `h0`): la tessera è grigia (sfumatura chiara→scura) con un ingranaggio argentato
  in rilievo; col fuoco sopra, nel Top Shelf, l'ingranaggio grande da solo, senza riquadro.

## Google TV (tema «Carta», 28/11/2026 notte; foto in `lab/ref/googletv/`)

Misurato sulle Impostazioni di Google TV (Android 16, emulatore Google TV non configurato: la Home di Google lì
resta sulla richiesta di accesso, quindi niente foto della Home). Misure in dp (1920 px = 960 dp).
- Fondo: pieno, blu molto scuro: colonna di sinistra #0B141A, pannello di destra #10191F. Nessuna trasparenza,
  nessuna sfocatura, nessun riflesso.
- Riga a fuoco: pillola piena #E4F3FF (azzurro chiarissimo), x 45→410, alta 68 (angoli = metà altezza), testo
  scuro; icona dentro un cerchio pieno #004A77 con il simbolo chiaro. Righe non a fuoco: niente fondo, testo
  bianco, sottotitolo grigio; icona in un cerchio #141D23.
- Intestazioni di sezione: maiuscolo piccolo #959EA7. Titolo pagina grande, regolare, bianco.
- Pulsanti della prima schermata (`g0`, `gc`): rettangoli arrotondati pieni #1E1E1E; a fuoco #E8E8EC col testo
  scuro e leggermente più grandi.
