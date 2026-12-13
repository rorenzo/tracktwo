# Piano di pianoB

Versione 0.2 del 09/12/2026 (0.1 dell'08/12/2026) · stato: **in esecuzione**: fasi 1 e 2 realizzate nel codice il 09/12/2026, da provare dal PO sul telefono e in auto (VER-010, VER-011); fasi 0, 3 e 4 da fare · revisione di Codex: da fare, dall'11/12/2026.

Questo piano non implementa nulla. È la fonte di requisiti, decisioni e attività di pianoB finché la fase 0 non li trasferisce nei registri del processo comune (`processo-sviluppo.md`, v1.2). Dopo l'esecuzione va in `docs/archivio/` (§3.1 del processo).

## 1. Richiesta e obiettivo

Richiesta del PO dell'08/12/2026, testuale:

> prepara un piano. senza impeemtare nulla. cabia il repo nostro con il nome corretto. inizializzato. io lo creo su github.
> la chiamiamo pianoB il logo proponilo tu. qualcisa che faccia pensare ad una musicassetta con un lato rotto e sostituito da un HDD.
> porttiamo a api 36, com.smallsnap.pianob. metti nel piano l'apertura dell'account fm.

Contesto. Le correzioni per Android Auto sono state proposte al progetto originale come due PR (08/12/2026). Il progetto originale ha PR aperte dal 2024 e nessuna attività di rilascio. Il PO usa quindi una propria versione e la vuole distribuire in privato dal proprio account Google Play esistente.

**Obiettivo.** pianoB è il lettore musicale personale del PO, derivato da Vinyl Music Player. Ha queste caratteristiche:
- identificativo `com.smallsnap.pianob`;
- destinazione Android 16 (API 36);
- distribuzione privata su Google Play, nella traccia di test interno;
- uso anche in Android Auto, senza l'opzione «Origini sconosciute».

**Fuori perimetro:**
- la pubblicazione in produzione;
- il passaggio a Media3/ExoPlayer;
- funzioni nuove oltre a quelle di questo piano.

«Account fm» è inteso come l'account API di **Last.fm**: l'app lo usa per biografie e immagini e oggi usa la chiave API del progetto Vinyl. Se l'intento era un altro, va corretto qui.

## 2. Stato di partenza (verificato l'08/12/2026)

| Tema | Stato |
|---|---|
| Base del codice | `main` = `7d417246`. È Vinyl 1.11.0 più le correzioni per Android Auto, la fine dei brani, la protezione delle playlist e lo shuffle per artista. È lo stesso codice dell'APK `7defbe28` provato in auto dal PO, con FLAC e MP3 (08/12/2026) |
| Livelli Android | `minSdk 19`, `targetSdk 33`, `compileSdk 34` |
| Strumenti di build | Gradle 8.6, AGP 8.4.0, Kotlin 1.9.24 con `kapt` (compilatore di Glide), Java 17 |
| Identificativo | `com.poupa.vinylmusicplayer` (namespace Java uguale). Varianti `playStore`, `fdroid`, `ci`. La variante `ci` è firmata con la chiave pubblica `ci-unsecured.jks` del progetto originale |
| Last.fm | Chiave API del progetto Vinyl scritta nel codice (`lastfm/rest/service/LastFMService.java`). Usata da dettagli album, dettagli artista ed editor dei tag |
| Deezer | Immagini degli artisti tramite l'API pubblica di Deezer, senza chiave |
| Rimandi a Vinyl | Schermata Informazioni (GitHub, valutazione su Play), segnalazione difetti (tracker di Vinyl), novità (link alle PR di Vinyl). Il nome «Vinyl» compare in 35 file di risorse, tutte le lingue comprese |
| Dati utente | Playlist nelle SharedPreferences, con chiavi **non esportabili**: l'esportazione delle impostazioni non le contiene. Cronologia, conteggi, coda ed esclusioni sono in database SQLite. Esiste l'esportazione delle playlist in M3U, ed esistono esportazione e importazione delle impostazioni |
| Manifest | `MusicService` esportato come `MediaBrowserService`, senza `foregroundServiceType`. Permessi `READ_MEDIA_AUDIO`, `READ_MEDIA_IMAGES`, `WRITE_SETTINGS`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`. Provider con autorità `${applicationId}` |
| Punti sensibili per API 34–36 | 13 file usano `onBackPressed`. 17 punti impostano i colori delle barre di sistema o gli inset. 2 `registerReceiver` senza flag di esportazione (errori del lint). C'è un `BootReceiver` per i widget |
| Librerie poco o non più mantenute | `material-dialogs 0.9.6`, `AndroidSlidingUpPanel`, `app-theme-helper`, `RecyclerView-FastScroll`, `SeekArc` (da JitPack), `android-observablescrollview`, `advrecyclerview 0.11`, `material-intro`, `materialprogressbar`. Il progetto originale ha i rami `remove-material-dialogs` e `sliding-panel` (pannello del lettore con BottomSheet, incompleto) |
| Codice nativo | Nessuna libreria `.so` nell'APK: il requisito di Play sulle pagine da 16 KB non si applica |
| Ambiente di sviluppo | Indicazione originaria superata da DEC-024: dal 13/12 si eseguono anche prove su emulatore (VER-019), oltre a test, lint, build e collaudo del PO |

### 2.1 Stato al 09/12/2026

Decisioni del PO del 09/12/2026: logo approvato (DEC-001), `minSdk 26` (DEC-002), versione 1.0.0 (DEC-003), tutte le lingue (DEC-010), librerie e configurazione allo stato dell'arte (DEC-008), Last.fm sostituito con ListenBrainz (DEC-011), bug dei ricevitori da correggere (PB-013).

| Tema | Stato |
|---|---|
| Commit | `6ef5561d` fine dei brani, `8e3b89a5` strumenti, `82d49ff1` identità, `7e5d33d9` ricevitori, `36d0186f` MusicBrainz/ListenBrainz, `bd354ae9` Android 16, poi documentazione |
| Livelli Android | `minSdk 26`, `targetSdk 36`, `compileSdk 37` (richiesto da AndroidX core 1.19 e Glide 5) |
| Strumenti di build | Gradle 9.9.3, AGP 9.5.3 con Kotlin integrato, Kotlin 2.5.0, catalogo delle versioni `gradle/libs.versions.toml`; niente `kapt` né data binding (Glide con il processore Java). Gradle gira con un JDK dal 17 |
| Identificativo | `com.smallsnap.pianob`; varianti `play` (bundle per Play) e `prova` (`.prova`, «pianoB prova», icona arancione) |
| Servizi esterni | MusicBrainz, ListenBrainz, Wikidata, Wikipedia, Cover Art Archive, Deezer; nessuna chiave. Last.fm e la sua chiave tolti |
| Verifiche fatte | build `prova` debug e release (R8), 70 test di unità, lint senza errori nuovi (baseline `app/lint-baseline.xml`, 385 rilievi preesistenti) |
| Da verificare dal PO | tutto schermo schermata per schermata (PB-014), Indietro (PB-015), avvio da Android Auto con l'app chiusa su Android 16 (PB-012), biografie e copertine (PB-030), convivenza con Vinyl (PB-001) |

Requisiti di Google Play verificati l'08/12/2026:
- dal 31/08/2026 un'app nuova deve puntare ad API 36;
- la traccia di test interno non ha revisione del fattore di forma Android Auto;
- un'app installata da Play è una fonte attendibile per Android Auto.

Fonti:
- [Requisito del livello API](https://developer.android.com/google/play/requirements/target-sdk)
- [Distribute to cars](https://developer.android.com/training/cars/distribute)
- [Testing in real vehicles](https://developer.android.com/training/cars/testing)

## 3. Repository (fatto l'08/12/2026)

- **Cartella:** la cartella del clone di Vinyl è diventata quella di pianoB. La storia del progetto originale è conservata: attribuzione degli autori (GPLv3) e possibilità di riprendere correzioni dall'originale.
- **Remoti:**
  - `origin` = `git@github.com:rorenzo/pianoB.git`, da creare;
  - `upstream` = il progetto originale;
  - `vinyl-fork` = il fork del PO che porta le due PR.
- **Rami:**
  - `main` è il ramo di pianoB;
  - `vinyl-master` segue il master originale;
  - `android-auto-mp3-fix` è il ramo di prova da cui nasce `main`;
  - `fix-android-auto-and-stuck-tracks` e `android-auto-artist-shuffle` sono i rami delle PR, da conservare finché le PR sono aperte.
- **Da fare dal PO:**
  - creare su GitHub il repository `pianoB` **vuoto**, senza README, licenza né `.gitignore`, altrimenti il primo push va in conflitto;
  - poi, dalla cartella del progetto, eseguire `git push -u origin main`.

  Se il repository sta sotto un altro proprietario: `git remote set-url origin <url>`. La visibilità segue DEC-004.

## 4. Logo (proposta)

- **File:**
  - [docs/grafica/pianob-logo.svg](../grafica/tracktwo-logo.svg): icona a colori 512×512 per Play;
  - [docs/grafica/pianob-logo-monocromatico.svg](../grafica/tracktwo-logo-monocromatico.svg): icona a tema e notifica;
  - [docs/grafica/pianob-logo-anteprima.png](../grafica/tracktwo-logo-anteprima.png): anteprima a 512, 192, 96, 48 e 32 px, con maschera rotonda e squircle.
- **Idea.** Una musicassetta il cui **lato B** è rotto e sostituito da un disco rigido: è il «piano B».
  - A sinistra: guscio scuro, etichetta con le strisce e la lettera B, bobina con il nastro.
  - Oltre una crepa a zig-zag: alluminio, piatto, braccio della testina, connettore SATA al posto dell'apertura della testina.
  - Dal fondo della crepa esce un ricciolo di nastro.
- **Vincoli rispettati:**
  - solo forme geometriche, senza testo, quindi si converte in VectorDrawable;
  - la versione monocromatica ha una sola tinta.
- **Da rifinire in fase 1:**
  - l'icona adattiva, con il disegno ridotto nella zona sicura (circa il 61% del lato): con la maschera rotonda oggi i bordi della cassetta vengono tagliati;
  - un'icona di notifica semplificata, perché a 24 dp i dettagli della monocromatica si confondono.

## 5. Requisiti proposti

Sigla `PB`; ultimo assegnato: PB-040. Tutti in stato *proposto*: li approva il PO (PROC-15). Le procedure citate sono al §7.

### 5.1 Identità e distribuzione

#### PB-001 · Identificativo com.smallsnap.pianob, accanto a Vinyl

Stato: realizzato il 09/12/2026, da verificare (VER-010)
Fonte: richiesta del PO del 08/12/2026
Specifica: nessuna
Verifica: VER-001, VER-010

L'app si installa con `applicationId` `com.smallsnap.pianob`. Convive sullo stesso telefono con Vinyl del Play Store e con Vinyl DEBUG: provider, azioni broadcast, widget e scorciatoie restano distinti e ognuna ha i propri dati. Il namespace Java resta `com.poupa.vinylmusicplayer` (DEC-007). Accettazione: le tre app installate insieme si avviano e riproducono senza errori di installazione né interferenze.

#### PB-002 · Nome «pianoB» in ogni superficie

Stato: realizzato il 09/12/2026, da verificare (VER-002, VER-010)
Fonte: richiesta del PO del 08/12/2026
Specifica: nessuna
Verifica: VER-002, VER-010

Il nome visibile è «pianoB» in:
- launcher;
- Android Auto;
- notifiche e widget;
- impostazioni di sistema;
- schermata Informazioni;
- messaggi (oggi 35 file di risorse dicono Vinyl).

Le lingue mantenute seguono DEC-010. Il riferimento all'origine compare soltanto come credito (PB-004). Accettazione: nessuna occorrenza di «Vinyl» nelle risorse, salvo i crediti.

#### PB-003 · Logo pianoB in tutte le forme richieste

Stato: realizzato il 09/12/2026 (DEC-001), da verificare (VER-010)
Fonte: richiesta del PO del 08/12/2026
Specifica: nessuna
Verifica: VER-002, VER-010

Il logo approvato (DEC-001) è presente in queste forme:
- icona adattiva, con primo piano nella zona sicura, sfondo e livello monocromatico per le icone a tema;
- icona Play 512×512;
- icona di notifica;
- icona della variante di prova, distinguibile da quella di Play (PB-008).

Accettazione: l'icona è riconoscibile a 48 px, con le maschere rotonda e squircle e nelle icone a tema.

#### PB-004 · Avvisi di origine e di licenza (GPLv3)

Stato: realizzato il 09/12/2026; corretto il 12/12/2026 su segnalazione del PO («la pagina informazioni fa ancora riferimento a vinyl»): i crediti presentavano i manutentori e i contributori di Vinyl come quelli dell'app e l'elenco delle licenze era intestato a Vinyl. Ora pianoB e il suo autore vengono prima, Vinyl è nominato come progetto d'origine, e l'elenco delle licenze è rigenerato sulle librerie attuali (`script/build-credits-page` con `SKIP_FETCH=1`, `script/build-licenses-page`). Da verificare (VER-002, VER-010)
Fonte: licenza GPLv3 del progetto originale; richiesta del PO del 08/12/2026
Specifica: nessuna
Verifica: VER-002

README e schermata Informazioni dicono che:
- pianoB deriva da Vinyl Music Player, con il link al progetto e gli autori;
- è modificata dall'08/12/2026;
- è distribuita con licenza GPLv3, con il link al sorgente di pianoB.

`LICENSE` e gli avvisi di copyright esistenti restano. Accettazione: l'ispezione trova gli avvisi nel repository e nell'app.

#### PB-005 · Rimandi verso pianoB, non verso Vinyl

Stato: realizzato il 09/12/2026, da verificare (VER-002)
Fonte: richiesta del PO del 08/12/2026
Specifica: nessuna
Verifica: VER-002

Segnalazione dei difetti, sorgente, valutazione su Play e novità puntano al repository o alla scheda di pianoB, oppure vengono tolti. Nessuna funzione manda l'utente al tracker o alla scheda di Vinyl come se fosse la stessa app. Accettazione: nessun URL di Vinyl nel codice, salvo i crediti.

#### PB-006 · Distribuzione privata su Google Play, test interno

Stato: variante `play` realizzata il 09/12/2026; console e chiave di caricamento del PO da fare (fase 0)
Fonte: richiesta del PO del 08/12/2026
Specifica: nessuna
Verifica: VER-013

pianoB si pubblica come app nuova nell'account sviluppatore esistente del PO, sulla traccia di test interno, con l'elenco di tester definito dal PO. Il pacchetto è un AAB firmato con la chiave di caricamento del PO; la firma di distribuzione è di Play (Play App Signing). Accettazione:
- il PO installa pianoB dal link di adesione;
- riceve dal Play Store l'aggiornamento a una release successiva.

#### PB-007 · pianoB in Android Auto, installata da Play

Stato: da fare (fase 4)
Fonte: richiesta del PO del 08/12/2026
Specifica: nessuna
Verifica: VER-011, VER-013

Il fattore di forma Android Auto è attivo nella console. In auto pianoB compare e riproduce con l'opzione «Origini sconosciute» di Android Auto **disattivata**. Accettazione: libreria navigabile e riproduzione in auto con l'opzione disattivata.

#### PB-008 · Variante di prova da installare a mano

Stato: realizzato il 09/12/2026
Fonte: piano del 08/12/2026, per provare in auto prima di caricare su Play
Specifica: nessuna
Verifica: VER-001, VER-011

Una variante di prova, con suffisso dell'identificativo, nome «pianoB prova» e icona distinta, si installa a mano accanto alla versione di Play. Si firma con la chiave di debug salvata in `~/.android/debug.keystore`. Accettazione: le due varianti coesistono e in Android Auto si distinguono.

### 5.2 Piattaforma Android 16

#### PB-010 · Destinazione Android 16 (API 36)

Stato: realizzato il 09/12/2026, da verificare (VER-013)
Fonte: richiesta del PO del 08/12/2026; requisito di Google Play per le app nuove (31/08/2026)
Specifica: nessuna
Verifica: VER-001, VER-013

`targetSdk 36` e `compileSdk 36`, con Gradle, AGP, Kotlin e il processore delle annotazioni aggiornati a versioni che supportano API 36 (DEC-008). Il lint non ha errori nuovi rispetto alla baseline. Accettazione:
- la build e i test di unità passano;
- Play Console accetta il caricamento.

#### PB-011 · Versione minima di Android

Stato: realizzato il 09/12/2026 (DEC-002: 26)
Fonte: piano del 08/12/2026
Specifica: nessuna
Verifica: VER-001

`minSdk` secondo DEC-002. Le diramazioni del codice per le versioni escluse si possono togliere solo dove semplificano il passaggio ad API 36.

#### PB-012 · Riproduzione in primo piano da ogni avvio, Android 14–16

Stato: realizzato il 09/12/2026, da verificare in auto (VER-011)
Fonte: cambi di comportamento di Android 14 e 15 per le app che vi puntano
Specifica: SPEC-SERVIZIO-01
Verifica: VER-010, VER-011

Il servizio dichiara `foregroundServiceType="mediaPlayback"` e il permesso `FOREGROUND_SERVICE_MEDIA_PLAYBACK`. La riproduzione parte e continua da questi avvii:
- app;
- notifica;
- cuffie e pulsanti multimediali;
- widget;
- Android Auto con l'app chiusa;
- ripresa dopo una telefonata.

Questi avvii non provocano eccezioni di avvio in primo piano né perdita del focus audio. Da Android 15 il focus audio si ottiene solo da app in primo piano o con un servizio in primo piano attivo. Il `BootReceiver` non può più avviare un servizio `mediaPlayback`. Accettazione: tutti gli avvii sul Pixel con Android 16, in auto compresa.

#### PB-013 · Ricevitori con esportazione dichiarata

Stato: realizzato il 09/12/2026
Fonte: cambi di comportamento di Android 14; errori del lint nel codice originale
Specifica: nessuna
Verifica: VER-001, VER-010

Ogni `registerReceiver` dichiara `RECEIVER_NOT_EXPORTED`, oppure `RECEIVER_EXPORTED` dove un'altra app deve poter inviare. Gli intent interni sono espliciti. Accettazione: il lint non segnala più `UnspecifiedRegisterReceiverFlag` e l'app si avvia su Android 14–16.

#### PB-014 · Interfaccia a tutto schermo senza contenuti coperti

Stato: realizzato il 09/12/2026 con una soluzione comune a tutte le schermate, da ispezionare (VER-010)
Fonte: cambi di comportamento di Android 15 e 16 (tutto schermo obbligatorio, non più disattivabile da API 36)
Specifica: SPEC-UI-01
Verifica: VER-010

Nessun contenuto e nessun comando è coperto da barra di stato, barra di navigazione (a gesti e a tre tasti) o ritaglio della fotocamera. Vale in tutte le schermate:
- principale, con il pannello del lettore chiuso e aperto;
- dettagli di album, artista, genere e playlist;
- ricerca e impostazioni;
- editor dei tag;
- Informazioni, segnalazione, introduzione e guida SAF.

I colori dinamici oggi applicati alle barre di sistema si adattano alle API che restano disponibili. Accettazione: ispezione in verticale e in orizzontale, con le due modalità di navigazione.

#### PB-015 · Tasto Indietro con le API di Android 16

Stato: realizzato il 09/12/2026, da verificare (VER-010)
Fonte: cambi di comportamento di Android 16 (Indietro predittivo predefinito: `onBackPressed` non viene più chiamato)
Specifica: nessuna
Verifica: VER-010

Indietro usa `OnBackPressedDispatcher` e mantiene il comportamento attuale: chiude nell'ordine il pannello del lettore espanso, la ricerca, la selezione multipla e il menu laterale, poi esce. L'animazione predittiva è ammessa. Accettazione: le stesse sequenze di oggi nei 13 punti che usano `onBackPressed`.

#### PB-016 · Permessi della libreria conformi a Play

Stato: da fare: `READ_MEDIA_IMAGES` ancora richiesto
Fonte: norme di Google Play sui permessi foto e video; cambi di comportamento di Android 13–16
Specifica: nessuna
Verifica: VER-010, VER-013

- **Accesso negato:** al primo avvio l'app chiede l'accesso all'audio; se l'utente lo nega, spiega come concederlo.
- **Immagini:** `READ_MEDIA_IMAGES` resta solo se Play lo ammette per l'uso che ne fa l'app. Altrimenti le immagini scelte dall'utente passano dal selettore di foto di sistema, e la scelta, se toglie una funzione, va al PO.
- **Editor dei tag:** continua a modificare i file con l'autorizzazione dell'utente.

Accettazione: Play Console non segnala violazioni sui permessi.

#### PB-017 · Nessuna funzione persa

Stato: da verificare (VER-010)
Fonte: PROC-07
Specifica: nessuna
Verifica: VER-001, VER-010, VER-011

Tutte le funzioni di Vinyl 1.11.0 e le correzioni del ramo di prova restano disponibili in pianoB. L'elenco di controllo sta in VER-010 e copre libreria, code, playlist, editor dei tag, widget, temi, impostazioni, esportazione e importazione, Android Auto, scorciatoie e suonerie. Accettazione: VER-010 senza regressioni rispetto a Vinyl DEBUG.

### 5.3 Funzioni già realizzate da conservare

Sono già nel codice di `main`, con test di unità e una prova in auto sull'APK `7defbe28` (08/12/2026). In pianoB vanno riverificate.

#### PB-020 · Libreria in Android Auto con l'app mai aperta

Stato: realizzato, da riverificare in pianoB (VER-011)
Fonte: problemi #1111, #1083 e #1228 del progetto originale; prova in auto del PO del 07/12/2026
Specifica: nessuna
Verifica: VER-001, VER-011

Se Android Auto avvia l'app senza la sua interfaccia, il servizio carica la libreria e la sincronizza. In auto album, artisti e playlist compaiono subito. I brani mancanti si tolgono da playlist, cronologia e coda solo con la libreria completa.

#### PB-021 · Fine del brano rilevata entro circa 1 s

Stato: realizzato, da riverificare in auto (VER-011)
Fonte: prove in auto del PO del 07–08/12/2026 e del 09/12/2026
Specifica: SPEC-SERVIZIO-01
Verifica: VER-001, VER-011

Se il lettore della piattaforma non segnala la fine del brano, il brano successivo parte circa 1 s dopo la fine:
- se la durata del formato è esatta (FLAC, Ogg, Opus, MP4/M4A, WAV);
- se l'uscita audio si è fermata.

La fine si misura anche con l'orologio, non solo con la posizione dichiarata dal lettore: la posizione raggiunta a ritmo normale più il tempo trascorso da allora. Così la fine è rilevata anche quando la posizione si ferma, oscilla di pochi millisecondi, rallenta o torna indietro da sola. È il caso della prova del 09/12/2026: un FLAC in offload in Android Auto, durata esatta, nessuna fine segnalata e 53 s di silenzio. Una pausa breve a metà brano non taglia l'audio: appena la posizione riprende a ritmo normale, la stima torna a seguirla.

Con durata stimata (MP3) valgono i margini maggiori: 10 s oltre la durata, e 5 s senza avanzamento negli ultimi 15 s. Con durata esatta la posizione ferma da sola non basta: si aspetta l'ora della fine. Una fine segnalata due volte non salta un brano. Vicino alla fine il log `VinylPlayback` riporta posizione, stima e uscita audio, per diagnosticare i casi rimasti.

#### PB-022 · Playlist protette dalla libreria incompleta

Stato: realizzato, da riverificare in pianoB
Fonte: problemi #1083 e #1228 del progetto originale
Specifica: nessuna
Verifica: VER-001

Le playlist non perdono brani mentre la libreria si carica, si azzera o si sincronizza.

#### PB-023 · Shuffle dell'artista in Android Auto

Stato: realizzato, da riverificare in pianoB (VER-011)
Fonte: richiesta del PO del 05/12/2026
Specifica: nessuna
Verifica: VER-001, VER-011

La pagina di un artista in Android Auto inizia con la voce «Shuffle artist». La voce riproduce tutti i brani dell'artista in ordine casuale, con lo shuffle attivo.

### 5.4 Servizi esterni e dati

#### PB-030 · Biografie, album e copertine da MusicBrainz e ListenBrainz, senza chiavi

Stato: realizzato il 09/12/2026 (DEC-011), da verificare (VER-010)
Fonte: richiesta del PO del 08/12/2026 («apertura dell'account fm»), sostituita dalla decisione del PO del 09/12/2026 (Last.fm è diventato a pagamento: «sostituiamo last.fm con ListenBrainz»); PROC-10
Specifica: nessuna (codice in `musicinfo/`, scelte in `MusicInfoLookup`)
Verifica: VER-001, VER-003, VER-010

pianoB non usa Last.fm né alcuna chiave. ListenBrainz non ha biografie né testi sugli album, e la sua ricerca per nome richiede il token di un utente; le informazioni vengono quindi dall'ecosistema MetaBrainz e da Wikimedia:
- **biografia dell'artista:** ricerca su MusicBrainz (nome → identificativo), metadati dell'artista da ListenBrainz (voce di Wikidata; in mancanza, le relazioni di MusicBrainz), riassunto della voce di Wikipedia nella lingua del telefono, altrimenti in inglese;
- **descrizione dell'album:** gruppo di pubblicazioni su MusicBrainz e sua voce di Wikidata, poi Wikipedia allo stesso modo;
- **copertina nell'editor dei tag:** fronte del gruppo di pubblicazioni nel Cover Art Archive, 1200 px.

Un risultato di MusicBrainz vale solo con lo stesso nome (punteggio da 80) o con punteggio da 95; le pagine di disambiguazione sono scartate. I testi di Wikipedia compaiono con fonte e licenza (CC BY-SA 4.0). Le richieste rispettano le regole dei servizi: identificazione dell'app con il suo repository, una richiesta al secondo a MusicBrainz, un nuovo tentativo se è occupato, risposte conservate 30 giorni. Accettazione:
- nessuna chiave nel repository e nell'app;
- la scheda di un artista noto mostra la biografia, quella di un album noto la descrizione; l'editor dei tag scarica la copertina.

#### PB-040 · Migrazione dei dati da Vinyl DEBUG

Stato: da fare (fase 3)
Fonte: piano del 08/12/2026
Specifica: nessuna
Verifica: VER-012

Le playlist di Vinyl DEBUG passano a pianoB con lo stesso contenuto e lo stesso ordine. Le impostazioni passano con la funzione di esportazione e importazione esistente. Cronologia e conteggi seguono DEC-005. Accettazione: per ogni playlist, stesso numero di brani e stesso ordine prima e dopo.

Note:
- le playlist non sono nell'esportazione delle impostazioni;
- la via da provare per prima è l'esportazione M3U da Vinyl DEBUG, seguita dalla migrazione delle playlist di sistema che pianoB esegue al primo avvio; se non basta, serve una funzione di importazione;
- Vinyl DEBUG resta installata finché la migrazione non è verificata.

## 6. Decisioni aperte

Ultimo assegnato: DEC-011.

### DEC-001 · Logo di pianoB

Stato: decisa dal PO il 09/12/2026: logo approvato («nuovo logo»), applicata in `82d49ff1`
Chi decide: PO
Descrizione: approvare il logo del §4 o chiederne un altro.
Opzioni e impatti:
- approvare: la fase 1 lo converte nelle forme di PB-003;
- chiedere modifiche: colori, crepa, nastro;
- un'altra idea: nuova proposta.

Raccomandazione: approvare e rifinire in fase 1 solo l'icona di notifica e la zona sicura.
Prossimo passo: il PO guarda `docs/grafica/pianob-logo-anteprima.png`.
Elementi toccati: PB-003

### DEC-002 · Versione minima di Android

Stato: decisa dal PO il 09/12/2026: 26 (Android 8), applicata in `8e3b89a5`
Chi decide: PO
Descrizione: oggi `minSdk 19` (Android 4.4). Le librerie AndroidX recenti richiedono 21 o più, e ogni versione supportata in più è codice da mantenere e provare.
Opzioni e impatti:
- **21:** minimo per le librerie;
- **26** (Android 8): toglie i rami per le versioni precedenti a Oreo (canali di notifica, servizi in primo piano);
- **29** (Android 10): un solo modello di archiviazione, ma esclude telefoni ancora in uso.

Raccomandazione: 26.
Prossimo passo: risposta del PO prima della fase 2.
Elementi toccati: PB-011

### DEC-003 · Numero di versione iniziale

Stato: decisa dal PO il 09/12/2026: 1.0.0, `versionCode` 1, applicata in `82d49ff1`
Chi decide: PO
Descrizione: pianoB è un'app nuova su Play, quindi il `versionCode` può ripartire.
Opzioni e impatti:
- **1.0.0** (`versionCode` 1), con «basata su Vinyl 1.11.0» nelle Informazioni;
- proseguire da 1.11.x: è più chiaro il legame con Vinyl, ma confonde le due app.

Raccomandazione: 1.0.0.
Prossimo passo: risposta del PO prima della fase 1.
Elementi toccati: PB-004, PB-006

### DEC-004 · Visibilità del repository su GitHub

Stato: aperta
Chi decide: PO
Descrizione: la GPLv3 obbliga a offrire il sorgente a chi riceve l'app.
Opzioni e impatti:
- **pubblico:** obbligo soddisfatto per chiunque;
- **privato:** basta se l'unico tester è il PO, ma con altri tester il sorgente va dato a ciascuno.

In entrambi i casi chiavi e password non entrano nel repository (PROC-10).
Raccomandazione: pubblico.
Prossimo passo: il PO lo sceglie creando il repository.
Elementi toccati: PB-004

### DEC-005 · Dati da migrare da Vinyl DEBUG

Stato: aperta
Chi decide: PO
Descrizione: playlist e impostazioni hanno una via di migrazione; cronologia, conteggi e preferiti no.
Opzioni e impatti:
- **solo playlist e impostazioni:** circa mezza giornata, compresa la verifica;
- **anche cronologia e conteggi:** serve una funzione di importazione dei database, circa una giornata in più.

Raccomandazione: solo playlist e impostazioni.
Prossimo passo: risposta del PO prima della fase 3.
Elementi toccati: PB-040

### DEC-006 · Modo di pubblicazione su Play

Stato: aperta
Chi decide: PO
Descrizione: come arriva l'AAB nella traccia di test interno.
Opzioni e impatti:
- **a mano:** build locale e caricamento dalla console. Nessuna credenziale lascia la macchina;
- **GitHub Actions** con un account di servizio di Play: chiave di caricamento e credenziale su GitHub, che richiedono una decisione del PO (§5.8).

Raccomandazione: a mano. Il flusso CI resta solo per build e test.
Prossimo passo: risposta del PO prima della fase 4.
Elementi toccati: PB-006

### DEC-007 · Namespace Java invariato

Stato: aperta
Chi decide: sviluppo
Descrizione: cambiare `applicationId` non richiede di rinominare i package Java.
Opzioni e impatti:
- **tenere `com.poupa.vinylmusicplayer`:** differenze minime e correzioni del progetto originale ancora applicabili;
- **rinominare:** modifica centinaia di file e chiude la strada alle correzioni dell'originale.

Raccomandazione: tenerlo.
Prossimo passo: confermare con la revisione di Codex.
Elementi toccati: PB-001

### DEC-008 · Strumenti di build per API 36

Stato: decisa dal PO il 09/12/2026 («aggiorna librerie e configurazione allo stato dell'arte»): AGP 9.5.3 con Kotlin integrato, Gradle 9.9.3, Kotlin 2.5.0, applicata in `8e3b89a5`. Glide resta con il processore Java: il suo KSP non supporta l'API generata
Chi decide: sviluppo
Descrizione: AGP 8.4 non supporta `compileSdk 36`.
Opzioni e impatti:
- **l'ultima AGP 8.x che supporta API 36,** con Kotlin 2.x e KSP al posto di `kapt` per Glide: salto minore;
- **AGP 9:** nuova DSL e Kotlin integrato, salto maggiore.

Raccomandazione: AGP 8.x. La scelta si fa con una build di prova all'inizio della fase 2.
Prossimo passo: build di prova in fase 2.
Elementi toccati: PB-010

### DEC-009 · Librerie non più mantenute

Stato: applicata per ora la seconda opzione: nessuna libreria sostituita, tutte compilano con API 37; per loro resta Jetifier (deprecato da AGP 9)
Chi decide: sviluppo
Descrizione: alcune librerie del §2 sono ferme da anni e arrivano da JitPack.
Opzioni e impatti:
- **sostituirle tutte:** molto lavoro, senza beneficio dove funzionano;
- **sostituire solo quelle che si rompono con API 36** e includere nel repository quelle a rischio di sparire da JitPack.

Raccomandazione: la seconda. I rami `remove-material-dialogs` e `sliding-panel` del progetto originale sono un punto di partenza.
Prossimo passo: inventario in fase 2.
Elementi toccati: PB-010, PB-014, PB-015

### DEC-010 · Lingue dell'interfaccia

Stato: decisa dal PO il 09/12/2026: tutte le lingue, applicata in `82d49ff1`
Chi decide: PO
Descrizione: Vinyl ha molte traduzioni, e il nome del prodotto va cambiato in ciascuna.
Opzioni e impatti:
- **tenerle tutte:** la sostituzione è meccanica;
- **solo italiano e inglese:** meno file, ma lingue perse.

Raccomandazione: tenerle tutte.
Prossimo passo: risposta del PO prima della fase 1.
Elementi toccati: PB-002

### DEC-011 · Last.fm sostituito

Stato: decisa dal PO il 09/12/2026, applicata in `36d0186f`
Chi decide: PO
Descrizione: Last.fm è diventato a pagamento; il PO ha chiesto se si potesse continuare con la chiave di Vinyl, poi ha deciso: «in pianoB sostituiamo last.fm con ListenBrainz».
Opzioni e impatti:
- **chiave di Vinyl:** scartata. È intestata al progetto Vinyl, le condizioni d'uso di Last.fm non ammettono la chiave di un altro, e una revoca colpirebbe entrambe le app;
- **ListenBrainz con MusicBrainz e Wikipedia:** nessuna chiave, servizi aperti. ListenBrainz non ha testi propri, quindi le biografie vengono da Wikipedia (PB-030);
- **togliere biografie e copertine:** perdita di funzioni (PB-017).

Esito: la seconda. L'invio degli ascolti a ListenBrainz (scrobbling con il token dell'utente) è una funzione nuova, non chiesta: resta una proposta.
Elementi toccati: PB-030

## 7. Procedure di verifica previste

Ultimo assegnato: VER-013. Diventano `docs/progetto/test.md` in fase 0.

| Procedura | Fase | Metodo | Requisiti |
|---|---|---|---|
| VER-001 · Build, test di unità e lint | sviluppo | test, automatica: `testCiDebugUnitTest`, `testCiReleaseUnitTest`, build delle varianti, lint confrontato con la baseline | PB-001, PB-008, PB-010, PB-011, PB-013, PB-017, PB-020…023, PB-030 |
| VER-002 · Ispezione di nome, logo, avvisi e rimandi | sviluppo | ispezione, automatica dove possibile (ricerca di «Vinyl» e degli URL nelle risorse e nel codice) | PB-002…005 |
| VER-003 · Nessuna chiave nel repository | sviluppo | analisi, automatica (ricerca di chiavi e file di chiavi versionati) | PB-030 |
| VER-004 · Controllo dei collegamenti del processo | sviluppo | analisi, automatica | nessuno: scopo tecnico, processo comune |
| VER-010 · Prova sul telefono | collaudo | dimostrazione, manuale, PO sul telefono: elenco di controllo delle funzioni, tutto schermo, Indietro, avvii del servizio, permessi, convivenza con Vinyl | PB-001…003, PB-012…017 |
| VER-011 · Prova in auto | collaudo | dimostrazione, manuale, PO: libreria con app chiusa, fine dei brani FLAC e MP3, shuffle per artista, avvio da Android Auto | PB-007, PB-008, PB-012, PB-017, PB-020, PB-021, PB-023 |
| VER-012 · Prova della migrazione | collaudo | dimostrazione, manuale: playlist confrontate prima e dopo | PB-040 |
| VER-013 · Pubblicazione nel test interno | rilascio | dimostrazione, esterna: caricamento accettato, installazione da Play, aggiornamento, Android Auto con «Origini sconosciute» disattivata | PB-006, PB-007, PB-010, PB-016 |

## 8. Fasi

Ogni fase si chiude con un commit per funzionalità, la verifica e il consuntivo (§7 del processo). C'è una revisione di Codex prima del codice di ogni fase e una dopo. Il push lo fa il PO.

### Fase 0 · Preparazione (nessun codice)

Stato: da fare, salvo le decisioni prese il 09/12/2026 (§2.1). Il punto 4 (account Last.fm) non serve più (DEC-011).

1. **Repository.** Fatto l'08/12/2026 (§3). Il PO crea `pianoB` vuoto su GitHub ed esegue `git push -u origin main`.
2. **Revisione di Codex del piano,** dall'11/12/2026. I rilievi accolti aggiornano il piano; quelli respinti si annotano con il motivo.
3. **Decisioni del PO:** DEC-001, 002, 003, 004, 005, 006 e 010.
4. **Account Last.fm (PO):**
   1. Entrare con l'account Last.fm del PO (crearlo se manca) su `https://www.last.fm/api/account/create`.
   2. Compilare con: nome dell'applicazione «pianoB», una breve descrizione («lettore musicale personale; legge biografie e copertine»), nessun URL di callback.
   3. Conservare chiave API e segreto condiviso nel gestore di password. pianoB usa solo la chiave; il segreto non serve.
   4. Il PO scrive la chiave in `local.properties`, nella cartella del progetto, come `lastfm.api.key=…`. Il file è già escluso da Git; la chiave non passa dalla chat.
   5. Leggere le condizioni d'uso dell'API e annotare in PB-030 eventuali obblighi di attribuzione.
5. **Play Console (PO):**
   1. Creare l'app «pianoB»: lingua italiano, app, gratuita.
   2. Abilitare Play App Signing, proposto per le app nuove.
   3. Nella traccia di test interno, creare l'elenco dei tester con l'account Google del PO.
   4. In «Impostazioni avanzate → Fattori di forma» aggiungere Android Auto e accettarne i termini.
   5. Il nome del pacchetto `com.smallsnap.pianob` si lega all'app al primo caricamento e non si cambia più.
6. **Chiave di caricamento (PO, in locale):**
   1. Generarla con `keytool` in una cartella fuori dal repository, per esempio in una cartella di chiavi accanto ai progetti.
   2. Tenerne una copia di riserva e mettere la password nel gestore di password.

   Con Play App Signing, se la chiave si perde, il supporto di Play può sostituirla.
7. **Adozione del processo, passo 1:**
   1. Scrivere `README.md` come indice del progetto.
   2. Creare `docs/progetto/` con requisiti, architettura (componenti e matrice di progetto), test, decisioni, `todo.md` e `done.md`, più `docs/deploy.md`.
   3. Trasferirvi requisiti, decisioni e procedure di questo piano con gli stessi identificativi.
   4. Copiare il controllo dei collegamenti v1.2 già in uso negli altri progetti.
   5. Creare l'elenco delle lacune (`docs/progetto/lacune.json`).
   6. Aggiungere `dist/` a `.gitignore`.

   Sono lacune iniziali:
   - i contratti delle API usate: OpenAPI per le chiamate a Last.fm e Deezer, specifica di interfaccia per il `MediaBrowserService` offerto ad Android Auto;
   - le specifiche recuperate SPEC-SERVIZIO-01 (avvio, focus, fine dei brani) e SPEC-UI-01 (inset e barre di sistema).

### Fase 1 · Identità (ancora con API 33)

Stato: realizzata il 09/12/2026 (`82d49ff1`, `36d0186f`), salvo la chiave di caricamento del PO; il PO prova la variante `prova`.

L'identità cambia prima della piattaforma, così le regressioni dei due passaggi restano separate.

1. **Varianti di build:**
   - `play`: AAB firmato con la chiave di caricamento, letta da un file locale non versionato;
   - `prova`: APK con suffisso, nome e icona distinti (PB-008).

   Le varianti `playStore`, `fdroid` e `ci` del progetto originale si tolgono, e il flusso CI si adegua. La chiave `ci-unsecured.jks` non si usa mai per Play.
2. **Identificativo e versione:** `applicationId` `com.smallsnap.pianob` (PB-001), numero di versione secondo DEC-003.
3. **Nome «pianoB** nelle risorse (PB-002) e logo nelle forme di PB-003.
4. **Informazioni, README e avvisi** (PB-004). Rimandi verso pianoB (PB-005).
5. **Chiave Last.fm** da `local.properties` a `BuildConfig`. La chiave di Vinyl esce dal codice (PB-030).
6. **Verifica:** VER-001…003. Il PO prova la variante `prova` sul telefono e in auto: in parte VER-010 e VER-011.

### Fase 2 · Android 16 (API 36)

Stato: realizzata il 09/12/2026 in un solo passo (`8e3b89a5`, `7e5d33d9`, `bd354ae9`), su richiesta del PO di proseguire fino in fondo; resta PB-016. Il PO prova la variante `prova` (VER-010, VER-011).

Il livello di destinazione sale un passo alla volta (34, 35, 36), un commit per passo. All'inizio di ogni passo si rilegge l'elenco ufficiale dei cambi di comportamento di quella versione.

1. **Strumenti** (DEC-008): Gradle, AGP, Kotlin, KSP, `compileSdk 36`, librerie AndroidX aggiornate, `minSdk` secondo DEC-002. L'inventario delle librerie decide cosa sostituire (DEC-009).
2. **API 34:**
   - tipo `mediaPlayback` e relativo permesso;
   - flag dei ricevitori e intent espliciti (PB-012, PB-013).
3. **API 35:**
   - tutto schermo (PB-014), il lavoro maggiore;
   - ordine fra avvio in primo piano e richiesta del focus audio;
   - `BootReceiver` che non avvia più la riproduzione (PB-012).
4. **API 36:**
   - Indietro predittivo (PB-015);
   - orientamento e ridimensionamento ignorati sugli schermi grandi;
   - altri cambi dell'elenco ufficiale.
5. **Permessi e norme di Play** (PB-016): uso di `READ_MEDIA_IMAGES`, e una decisione del PO se togliere il permesso cambia una funzione.
6. **Verifica:** VER-001 a ogni passo. Il PO prova la variante `prova` sul telefono con Android 16 (VER-010) e in auto (VER-011).

### Fase 3 · Migrazione dei dati

Si prova la via M3U di PB-040. Se non basta e DEC-005 lo prevede, si scrive la funzione di importazione. Il PO esegue VER-012 con le proprie playlist; Vinyl DEBUG resta installata fino all'esito.

### Fase 4 · Pubblicazione nel test interno

1. Commit in fase di consuntivo, poi build AAB (`play`) e caricamento secondo DEC-006 e `docs/deploy.md`.
2. Nella console vanno compilate le sezioni richieste anche per il test interno. Ci si aspetta la dichiarazione dei servizi in primo piano (`mediaPlayback`) e, se richiesta, l'informativa sulla privacy: nessun dato raccolto; a Last.fm e Deezer vanno solo nomi di artisti e album.
3. Il PO installa da Play, verifica l'aggiornamento con una seconda release ed esegue VER-013 e VER-011 con l'opzione «Origini sconosciute» disattivata.
4. Vinyl DEBUG si disinstalla solo dopo VER-012 e VER-013 superate.

### Fase 5 · Esercizio

- Ogni release segue `docs/deploy.md`, con `versionCode` crescente.
- Ogni tanto `git fetch upstream` mostra se il progetto originale si muove; le sue correzioni si valutano una per una.
- Le PR aperte sul progetto originale restano sui loro rami finché sono aperte.

## 9. Stime (indicative)

| Fase | Sviluppo | PO |
|---|---|---|
| 0 | mezza giornata (processo) | 1–2 ore (GitHub, Last.fm, Play Console, chiave, decisioni) |
| 1 | 1 giorno | prova sul telefono e in auto |
| 2 | 3–5 giorni, soprattutto per il tutto schermo e le librerie | prove a ogni passo |
| 3 | da mezza a una giornata e mezza (DEC-005) | prova con le proprie playlist |
| 4 | mezza giornata | console, installazione, prova in auto |

Le stime della fase 2 sono le più incerte. Dipendono da quante librerie si rompono con API 36: lo dirà l'inventario.

## 10. Rischi

| Rischio | Effetto | Mitigazione |
|---|---|---|
| Tutto schermo più esteso del previsto: i colori delle barre sono gestiti da `app-theme-helper` | Fase 2 più lunga | Passo dedicato (API 35), ispezione schermata per schermata, SPEC-UI-01 |
| Librerie che si rompono o spariscono da JitPack | Build non riproducibile | Inventario e copie nel repository delle librerie a rischio (DEC-009) |
| Focus audio e avvio in primo piano da Android Auto con API 35 | Nessun suono avviando dall'auto | Prova in auto a ogni passo (VER-011), SPEC-SERVIZIO-01 |
| Rilevamento della fine dei brani diverso nella versione di Play | Ritorno del silenzio fra i brani | VER-011 ripetuta in fase 4; log `VinylPlayback` mantenuto |
| Corse fra la fine di un brano e i comandi dell'utente, rilevate dalla revisione di Codex del 07/12/2026 (R1, la R2 non è arrivata) e non ancora corrette: una pausa o un salto nello stesso istante della fine può far avanzare a brano fermo o saltare un brano | Brano saltato o avanzamento in pausa, raro | Da correggere con un'identità degli eventi di fine brano; revisione di Codex dall'11/12/2026 |
| Norme di Play su permessi e servizi in primo piano | Caricamento bloccato o avvisi | PB-016, dichiarazioni in fase 4 |
| Perdita della chiave di caricamento o della chiave di debug | Nessun aggiornamento della variante interessata | Copie di riserva; per Play, sostituzione tramite il supporto |
| Verifica degli sviluppatori per le app installate fuori da Play (mondo intero dal 2027) | La variante `prova` richiederà `adb` o la procedura avanzata | Nessuna per Play; la variante `prova` si installa con `adb` |
| Indicazione storica superata da DEC-024 | Verifica anche su emulatore locale (VER-019) | Telefono e auto completano il collaudo |
| Codice dell'interfaccia non coperto da test automatici | Regressioni scoperte tardi | Confronto con Vinyl DEBUG in VER-010; nessuna funzione tolta senza decisione |

## 11. Cosa serve dal PO, in ordine

1. Creare `pianoB` vuoto su GitHub ed eseguire `git push -u origin main` (§3, DEC-004).
2. Rispondere a DEC-005 e 006 prima delle fasi 3 e 4 (DEC-001, 002, 003 e 010 decise il 09/12/2026).
3. ~~Aprire l'account API di Last.fm~~: non serve più (DEC-011).
4. Creare l'app nella Play Console e generare la chiave di caricamento (fase 0, punti 5–6).
5. Fare le prove sul telefono e in auto previste a ogni fase: ora la variante `prova` di fasi 1 e 2 (docs/deploy.md).

Nota del 13/12/2026: le due indicazioni storiche di esclusione dell’emulatore sono superate da DEC-024 e VER-019 in `docs/progetto/`: le prove su emulatore fanno ora parte dello sviluppo.
