# Il lato KIPTV del canale diretto

`khome-channel.patch` è la modifica da applicare al repository di KIPTV perché la sua app TV consegni il
proprio scaffale a KHome (KHOME-PLAN.md § 5). **Non è applicata**: il repository di KIPTV non è stato toccato.

- Cosa cambia: `android/app-tv/.../homescreen/HomeScreenPublisher.kt` (+112 righe: `pushToKHome` nei tre
  punti in cui già pubblica o ritira le righe di sistema — pubblicazione normale, playlist bloccata col PIN,
  uscita dall'account) e due righe `<queries>` nel manifest della TV.
- Provata il 27/11/2026 su emulatore Google TV 16 con KIPTV 4.0 di sviluppo e l'account dimostrativo: KIPTV
  ha consegnato 3 "continua a guardare" e KHome li ha mostrati senza il permesso di lettura di sistema.
  Lo stato "bloccata" e il rifiuto di una firma diversa sono provati con l'app finta (`lab/probe/feeder`).
- Per applicarla: `cd ~/APP/KIPTV && git apply ~/APP/KHome/kiptv-side/khome-channel.patch`, poi le regole di
  KIPTV (è solo Android TV/Fire per natura; voce delle novità quando esce KHome).
- ⚠️ Le impronte in `KHOME_CERTIFICATES` sono quelle di KIPTV (Play e APK). Perché valgano anche per KHome,
  alla creazione di KHome su Play va scelto **"usa la stessa chiave di un'altra app"** (quella di KIPTV);
  altrimenti va aggiunta lì l'impronta nuova di KHome.
