# Requisiti di TrackTwo

Registro dei requisiti (processo comune §5.1, PROC-01). Sigla `PB`, un blocco per requisito; il registro si scrive a mano.

Ultimo assegnato: PB-051

Origine: i requisiti PB-001…PB-040 vengono dal piano v0.2 del 09/12/2026, quando il prodotto si chiamava ancora pianoB, ora in [archivio](../archivio/piano-pianob.md), con gli stessi identificativi; PB-041…PB-051 dalla richiesta del PO del 12/12/2026. Gli stati «realizzato, da verificare» del piano sono diventati *parziale*: il codice c'è, l'esito corrente delle verifiche di sviluppo arriva con il primo rapporto (§6.3).

Stati ammessi: proposto, pianificato, parziale, implementato, differito, non previsto, superato, ritirato. Le prove del PO sul telefono e in auto sono procedure di collaudo: non cambiano lo stato «implementato» (§5.1).

## 1. Identità e distribuzione

#### PB-001 · Identificativo com.smallsnap.tracktwo, accanto a Vinyl

Stato: parziale
Fonte: richiesta del PO del 08/12/2026; rinomina del PO del 12/12/2026 (DEC-020)
Specifica: nessuna
Verifica: VER-001, VER-010

L'app si installa con `applicationId` `com.smallsnap.tracktwo`. Convive sullo stesso telefono con Vinyl del Play Store e con Vinyl DEBUG: provider, azioni broadcast, widget e scorciatoie restano distinti e ognuna ha i propri dati. Il namespace Java resta `com.poupa.vinylmusicplayer` (DEC-007). Accettazione: le tre app installate insieme si avviano e riproducono senza errori di installazione né interferenze.

Note:
- realizzato il 09/12/2026 (`82d49ff1`); collaudo VER-010 da eseguire.

#### PB-002 · Nome «TrackTwo» in ogni superficie

Stato: parziale
Fonte: richiesta del PO del 08/12/2026; rinomina del PO del 12/12/2026 (DEC-020)
Specifica: nessuna
Verifica: VER-002, VER-010

Il nome visibile è «TrackTwo» in launcher, Android Auto, notifiche e widget, impostazioni di sistema, schermata Informazioni e messaggi, in tutte le lingue mantenute (DEC-010). Il riferimento all'origine compare soltanto come credito (PB-004). Accettazione: nessuna occorrenza di «Vinyl» nelle risorse, salvo i crediti.

#### PB-003 · Logo TrackTwo in tutte le forme richieste

Stato: parziale
Fonte: richiesta del PO del 08/12/2026
Specifica: nessuna
Verifica: VER-002, VER-010

Il logo approvato (DEC-001) è presente come icona adattiva (primo piano nella zona sicura, sfondo, livello monocromatico per le icone a tema), icona Play 512×512, icona di notifica e icona della variante di prova distinguibile da quella di Play (PB-008). Accettazione: l'icona è riconoscibile a 48 px, con le maschere rotonda e squircle e nelle icone a tema.

#### PB-004 · Avvisi di origine e di licenza (GPLv3)

Stato: parziale
Fonte: licenza GPLv3 del progetto originale; richiesta del PO del 08/12/2026; segnalazione del PO del 12/12/2026
Specifica: nessuna
Verifica: VER-002, VER-010

README e schermata Informazioni dicono che TrackTwo nasce come fork di Vinyl Music Player (con il link al progetto e agli autori), che è modificata dall'08/12/2026 ed evolve per conto proprio, e che è distribuita con licenza GPLv3 con il link al sorgente di TrackTwo. Nei crediti TrackTwo e il suo autore vengono prima; manutentori e contributori di Vinyl sono nominati come quelli del progetto d'origine; l'elenco delle licenze comincia con TrackTwo. `LICENSE.txt` e gli avvisi di copyright esistenti restano. Accettazione: l'ispezione trova gli avvisi nel repository e nell'app, e nessun testo presenta le persone di Vinyl come autori di TrackTwo.

Note:
- corretto il 12/12/2026 (`ae0e930e`) dopo la segnalazione del PO: i crediti presentavano i manutentori di Vinyl come quelli dell'app.

#### PB-005 · Rimandi verso TrackTwo, non verso Vinyl

Stato: parziale
Fonte: richiesta del PO del 08/12/2026
Specifica: nessuna
Verifica: VER-002

Segnalazione dei difetti, sorgente, valutazione su Play e novità puntano al repository o alla scheda di TrackTwo, oppure vengono tolti. Nessuna funzione manda l'utente al tracker o alla scheda di Vinyl come se fosse la stessa app. Accettazione: nessun URL di Vinyl nel codice, salvo i crediti e la storia delle versioni.

#### PB-006 · Distribuzione privata su Google Play, test interno

Stato: parziale
Fonte: richiesta del PO del 08/12/2026
Specifica: nessuna
Verifica: VER-001, VER-013

TrackTwo si pubblica come app nuova nell'account sviluppatore esistente del PO, sulla traccia di test interno, con l'elenco di tester definito dal PO. Il pacchetto è un AAB firmato con la chiave di caricamento del PO; la firma di distribuzione è di Play (Play App Signing). Accettazione: il PO installa TrackTwo dal link di adesione e riceve dal Play Store l'aggiornamento a una release successiva.

Note:
- variante `play` realizzata il 09/12/2026; console e chiave di caricamento del PO da fare.

#### PB-007 · TrackTwo in Android Auto, installata da Play

Stato: pianificato
Fonte: richiesta del PO del 08/12/2026
Specifica: nessuna
Verifica: VER-011, VER-013

Il fattore di forma Android Auto è attivo nella console. In auto TrackTwo compare e riproduce con l'opzione «Origini sconosciute» di Android Auto disattivata. Accettazione: libreria navigabile e riproduzione in auto con l'opzione disattivata.

#### PB-008 · Variante di prova da installare a mano

Stato: parziale
Fonte: piano del 08/12/2026, per provare in auto prima di caricare su Play
Specifica: nessuna
Verifica: VER-001, VER-011

Una variante di prova, con suffisso dell'identificativo, nome «TrackTwo prova» e icona distinta, si installa a mano accanto alla versione di Play. Si firma con la chiave di debug della macchina di build. Accettazione: le due varianti coesistono e in Android Auto si distinguono.

## 2. Piattaforma Android 16

#### PB-010 · Destinazione Android 16 (API 36)

Stato: parziale
Fonte: richiesta del PO del 08/12/2026; requisito di Google Play per le app nuove (31/08/2026)
Specifica: nessuna
Verifica: VER-001, VER-013

`targetSdk 36`, con Gradle, AGP, Kotlin e processore delle annotazioni a versioni che supportano API 36 (DEC-008). Il lint non ha errori nuovi rispetto alla baseline. Accettazione: build e test di unità passano; Play Console accetta il caricamento.

#### PB-011 · Versione minima di Android

Stato: parziale
Fonte: piano del 08/12/2026
Specifica: nessuna
Verifica: VER-001

`minSdk` secondo DEC-002 (26, Android 8). Le diramazioni del codice per le versioni escluse si possono togliere solo dove semplificano il passaggio ad API 36.

#### PB-012 · Riproduzione in primo piano da ogni avvio, Android 14–16

Stato: parziale
Fonte: cambi di comportamento di Android 14 e 15 per le app che vi puntano
Specifica: nessuna
Verifica: VER-001, VER-010, VER-011

Il servizio dichiara `foregroundServiceType="mediaPlayback"` e il permesso `FOREGROUND_SERVICE_MEDIA_PLAYBACK`. La riproduzione parte e continua dall'app, dalla notifica, da cuffie e pulsanti multimediali, dal widget, da Android Auto con l'app chiusa e alla ripresa dopo una telefonata, senza eccezioni di avvio in primo piano né perdita del focus audio. Il `BootReceiver` non avvia un servizio `mediaPlayback`. Accettazione: tutti gli avvii sul Pixel con Android 16, in auto compresa.

Note:
- la specifica recuperata dell'avvio e della fine dei brani è da scrivere: matrice di progetto, CSCI-SERVIZIO «avvio e fine dei brani».

#### PB-013 · Ricevitori con esportazione dichiarata

Stato: parziale
Fonte: cambi di comportamento di Android 14; errori del lint nel codice originale
Specifica: nessuna
Verifica: VER-001, VER-010

Ogni `registerReceiver` dichiara `RECEIVER_NOT_EXPORTED`, oppure `RECEIVER_EXPORTED` dove un'altra app deve poter inviare. Gli intent interni sono espliciti. Accettazione: il lint non segnala `UnspecifiedRegisterReceiverFlag` e l'app si avvia su Android 14–16.

#### PB-014 · Interfaccia a tutto schermo senza contenuti coperti

Stato: parziale
Fonte: cambi di comportamento di Android 15 e 16 (tutto schermo obbligatorio da API 36)
Specifica: nessuna
Verifica: VER-010

Nessun contenuto e nessun comando è coperto da barra di stato, barra di navigazione (a gesti e a tre tasti) o ritaglio della fotocamera, in tutte le schermate: principale con il pannello del lettore chiuso e aperto, dettagli di album, artista, genere e playlist, ricerca, impostazioni, editor dei tag, Informazioni, segnalazione, introduzione e guida SAF. Accettazione: ispezione in verticale e in orizzontale, con le due modalità di navigazione.

Note:
- la specifica recuperata delle barre di sistema è da scrivere: matrice di progetto, CSCI-UI «tutto schermo».

#### PB-015 · Tasto Indietro con le API di Android 16

Stato: parziale
Fonte: cambi di comportamento di Android 16 (Indietro predittivo predefinito)
Specifica: nessuna
Verifica: VER-010

Indietro usa `OnBackPressedDispatcher` e chiude nell'ordine il pannello del lettore espanso, la ricerca, la selezione multipla e il menu laterale, poi esce. L'animazione predittiva è ammessa. Accettazione: le stesse sequenze di Vinyl nei punti che usavano `onBackPressed`.

#### PB-016 · Permessi chiesti solo se servono, con spiegazione se negati

Stato: pianificato
Fonte: norme di Google Play sui permessi foto e video; cambi di comportamento di Android 13–16; richiesta del PO del 12/12/2026 («fixiamo la richiesta dei permessi»)
Specifica: nessuna
Verifica: VER-001, VER-010, VER-013

- **Audio**: è l'unico permesso necessario (`READ_MEDIA_AUDIO`, fino ad Android 12 `READ_EXTERNAL_STORAGE`). Al primo avvio, dopo l'introduzione, l'app lo chiede; se viene negato mostra perché serve e, se Android non ripropone più la richiesta, porta alle impostazioni dell'app. Concesso dalle impostazioni, la libreria si carica al ritorno senza riavviare.
- **Notifiche**: `POST_NOTIFICATIONS` si chiede una volta, separatamente; negarlo non blocca nulla e non fa ripetere la richiesta a ogni avvio.
- **Immagini**: `READ_MEDIA_IMAGES` non c'è più. Le copertine nella cartella dell'album passano da PB-049; le immagini scelte dall'utente dal selettore di sistema, che non richiede permessi.
- **Editor dei tag**: continua a modificare i file con l'autorizzazione dell'utente.

Accettazione: con l'audio concesso e le notifiche negate l'app non chiede più nulla agli avvii successivi; con l'audio negato spiega e porta alle impostazioni; il manifesto non dichiara `READ_MEDIA_IMAGES`; Play Console non segnala violazioni sui permessi.

#### PB-017 · Nessuna funzione persa

Stato: parziale
Fonte: PROC-07
Specifica: SPEC-UI-02
Verifica: VER-001, VER-010, VER-011

Tutte le funzioni di Vinyl 1.11.0 e le correzioni del ramo di prova restano disponibili in TrackTwo, anche dopo la sostituzione delle librerie (PB-048). L'elenco di controllo sta in VER-010 e copre libreria, code, playlist, editor dei tag, widget, temi e colori scelti dall'utente, impostazioni, esportazione e importazione, Android Auto, scorciatoie e suonerie. Accettazione: VER-010 senza regressioni rispetto a Vinyl DEBUG.

## 3. Funzioni già realizzate da conservare

#### PB-020 · Libreria in Android Auto con l'app mai aperta

Stato: parziale
Fonte: problemi #1111, #1083 e #1228 del progetto originale; prova in auto del PO del 07/12/2026
Specifica: nessuna
Verifica: VER-001, VER-008, VER-011

Se Android Auto avvia l'app senza la sua interfaccia, il servizio carica la libreria e la sincronizza. In auto album, artisti e playlist compaiono subito. I brani mancanti si tolgono da playlist, cronologia e coda solo con la libreria completa.

#### PB-021 · Fine del brano rilevata entro circa 1 s

Stato: parziale
Fonte: prove in auto del PO del 07–08/12/2026 e del 09/12/2026
Specifica: nessuna
Verifica: VER-001, VER-011

Se il lettore della piattaforma non segnala la fine del brano, il brano successivo parte circa 1 s dopo la fine se la durata del formato è esatta (FLAC, Ogg, Opus, MP4/M4A, WAV) o se l'uscita audio si è fermata. La fine si misura anche con l'orologio: la posizione raggiunta a ritmo normale più il tempo trascorso da allora. Con durata stimata (MP3) valgono margini maggiori: 10 s oltre la durata, e 5 s senza avanzamento negli ultimi 15 s. Una pausa breve a metà brano non taglia l'audio; una fine segnalata due volte non salta un brano. Vicino alla fine il log `VinylPlayback` riporta posizione, stima e uscita audio.

Note:
- la specifica recuperata è da scrivere: matrice di progetto, CSCI-SERVIZIO «avvio e fine dei brani»;
- restano non corrette le corse fra la fine di un brano e una pausa o un salto nello stesso istante (revisione di Codex del 07/12/2026, R1): attività in `todo.md`.

#### PB-022 · Playlist protette dalla libreria incompleta

Stato: parziale
Fonte: problemi #1083 e #1228 del progetto originale
Specifica: nessuna
Verifica: VER-001

Le playlist non perdono brani mentre la libreria si carica, si azzera o si sincronizza.

#### PB-023 · Shuffle dell'artista in Android Auto

Stato: parziale
Fonte: richiesta del PO del 05/12/2026
Specifica: nessuna
Verifica: VER-001, VER-008, VER-011

La pagina di un artista in Android Auto inizia con la voce «Shuffle artist», che riproduce tutti i brani dell'artista in ordine casuale con lo shuffle attivo.

## 4. Servizi esterni e dati

#### PB-030 · Biografie e descrizioni degli album da servizi aperti, senza chiavi

Stato: parziale
Fonte: richiesta del PO del 08/12/2026, sostituita dalla decisione del PO del 09/12/2026 (DEC-011); PROC-10
Specifica: SPEC-INFO-01
Verifica: VER-001, VER-003, VER-005, VER-006, VER-014

TrackTwo non usa Last.fm né alcuna chiave. La biografia dell'artista viene da MusicBrainz (nome → identificativo), ListenBrainz (voce di Wikidata; in mancanza le relazioni di MusicBrainz) e dal riassunto della voce di Wikipedia nella lingua del telefono, altrimenti in inglese; la descrizione dell'album dal gruppo di pubblicazioni su MusicBrainz e dalla sua voce di Wikidata, poi Wikipedia allo stesso modo; nell'editor dei tag la copertina dal Cover Art Archive. Un risultato di MusicBrainz vale solo con lo stesso nome (punteggio da 80) o con punteggio da 95; le pagine di disambiguazione sono scartate. I testi di Wikipedia compaiono con fonte e licenza (CC BY-SA 4.0). Accettazione: nessuna chiave nel repository e nell'app; la scheda di un artista noto mostra la biografia, quella di un album noto la descrizione.

#### PB-040 · Migrazione dei dati da Vinyl DEBUG

Stato: pianificato
Fonte: piano del 08/12/2026
Specifica: nessuna
Verifica: VER-012

Le playlist di Vinyl DEBUG passano a TrackTwo con lo stesso contenuto e lo stesso ordine; le impostazioni con l'esportazione e importazione esistente; cronologia e conteggi secondo DEC-005. Accettazione: per ogni playlist, stesso numero di brani e stesso ordine prima e dopo.

Note:
- la via da provare per prima è l'esportazione M3U da Vinyl DEBUG seguita dalla migrazione delle playlist di sistema al primo avvio; Vinyl DEBUG resta installata finché la migrazione non è verificata.

#### PB-041 · Un interruttore separato per ogni servizio online

Stato: pianificato
Fonte: richiesta del PO del 12/12/2026 («inseriamo un interruttore separato per ogni servizio»)
Specifica: SPEC-INFO-01
Verifica: VER-001, VER-006, VER-014

Le impostazioni hanno una pagina «Servizi online» con un interruttore per ciascun servizio: biografie e descrizioni (Wikipedia, tramite MusicBrainz e ListenBrainz), immagini degli artisti (Wikimedia Commons, PB-045), copertine mancanti (Cover Art Archive, PB-043), testi (LRCLIB, PB-042), informazioni sul brano (MusicBrainz, PB-044). Ogni interruttore nomina il servizio e i dati inviati (nomi di artisti, album e brani, durata). Sopra gli interruttori resta la scelta della rete già esistente (sempre, solo Wi-Fi, mai), che vale per tutti. Con un interruttore spento quel servizio non riceve alcuna richiesta. Le impostazioni dei servizi entrano nell'esportazione delle impostazioni. Accettazione: con un interruttore spento nessuna richiesta a quel servizio compare nel log `MusicInfo`; con «mai» nessuna richiesta a nessun servizio.

#### PB-042 · Testi dei brani da LRCLIB quando il file non li ha

Stato: pianificato
Fonte: richiesta del PO del 12/12/2026 («aggiungiamo un servizio di recupero testi online open»)
Specifica: SPEC-INFO-01
Verifica: VER-001, VER-005, VER-006, VER-014

Se un brano non ha testo nei tag né in un file `.lrc`/`.txt` accanto, e l'interruttore dei testi è acceso, TrackTwo lo chiede a LRCLIB (servizio aperto, senza chiave) con titolo, artista, album e durata. Un testo sincronizzato ha la precedenza su quello semplice e scorre con il brano come i file `.lrc`; un brano segnato come strumentale non mostra testo. Il risultato, anche negativo, si conserva sul telefono e non si richiede di nuovo per 30 giorni; il file audio non viene modificato. La finestra dei testi indica la fonte («LRCLIB»). Il testo del file ha sempre la precedenza. Accettazione: un brano noto senza testo nel file mostra il testo di LRCLIB; con l'interruttore spento non mostra nulla e non fa richieste.

#### PB-043 · Copertine mancanti dal Cover Art Archive

Stato: pianificato
Fonte: richiesta del PO del 12/12/2026 («recupero copertine mancanti»)
Specifica: SPEC-INFO-01
Verifica: VER-001, VER-005, VER-006, VER-014

Se un album non ha copertina nei tag, nella libreria di sistema né nella cartella (PB-049), e l'interruttore delle copertine è acceso, TrackTwo cerca l'album su MusicBrainz e mostra il fronte del suo gruppo di pubblicazioni dal Cover Art Archive, ovunque compaia la copertina (elenchi, lettore, notifica, Android Auto). La copertina scaricata resta nella cache delle immagini; l'esito della ricerca, anche negativo, per 30 giorni. I file audio non vengono modificati: per scrivere la copertina nei tag resta l'editor dei tag. Le richieste a MusicBrainz rispettano il limite di una al secondo anche scorrendo una libreria grande. Accettazione: un album noto senza copertina la mostra; con l'interruttore spento resta l'immagine predefinita.

#### PB-044 · Informazioni sul brano da MusicBrainz

Stato: pianificato
Fonte: richiesta del PO del 12/12/2026 («informazioni sul brano»)
Specifica: SPEC-INFO-01
Verifica: VER-001, VER-005, VER-006, VER-014

La finestra «Dettagli» di un brano (dal menu del brano) mostra, oltre ai dati del file e se l'interruttore è acceso, dalla registrazione corrispondente su MusicBrainz: data della prima pubblicazione, autori (composizione e testo), produttori, generi, codici ISRC e il collegamento alla pagina della registrazione. La registrazione vale solo con stesso titolo e stesso artista, e durata entro 5 s quando è nota; altrimenti la finestra dice che non è stata trovata. Accettazione: un brano noto mostra almeno data e autori; un brano sconosciuto mostra i soli dati del file.

#### PB-045 · Immagini degli artisti da Wikimedia Commons, senza Deezer

Stato: pianificato
Fonte: richiesta del PO del 12/12/2026 («se possiamo sostituire deezer con servizio open meglio»); DEC-014
Specifica: SPEC-INFO-01
Verifica: VER-001, VER-003, VER-005, VER-006, VER-014

L'immagine di un artista viene dalla sua voce di Wikidata (proprietà «immagine», P18), trovata come per la biografia, e dal file corrispondente su Wikimedia Commons, con autore e licenza mostrati nella scheda dell'artista. TrackTwo non chiama più Deezer. Un artista senza immagine su Wikidata resta con l'immagine predefinita o con quella scelta dall'utente, che ha sempre la precedenza. Accettazione: un artista noto mostra l'immagine e il suo credito; nel codice non c'è più alcun riferimento a Deezer.

Note:
- le immagini su Commons coprono meno artisti di Deezer, soprattutto i meno noti: è la conseguenza accettata della scelta aperta (DEC-014).

#### PB-046 · Nomi di artisti, album e titoli normalizzati all'importazione

Stato: pianificato
Fonte: richiesta del PO del 12/12/2026 («normalizziamo i dati degli artisti, album e titoli all'importazione della libreria nei tag se non richiede troppo lavoro e appesantimento dell'app»); DEC-012
Specifica: SPEC-LIB-01
Verifica: VER-001, VER-007, VER-015

Con l'interruttore «Normalizza i nomi» acceso (predefinito), quando la libreria importa un brano TrackTwo normalizza artista, artista dell'album, album e titolo nella propria libreria, non nei file (DEC-012):
- forma Unicode composta, spazi ai bordi tolti e spazi ripetuti ridotti, caratteri invisibili e di controllo tolti;
- grafie diverse dello stesso artista (maiuscole, accenti, spazi, apostrofi tipografici) riunite sotto la grafia già presente nella libreria, cioè la prima importata; lo stesso per il nome dell'album dentro lo stesso album;
- «feat.», «ft.», «featuring» uniformati; gli artisti ospiti indicati nel campo artista di un brano diventano artisti aggiuntivi del brano, senza toccare l'artista dell'album;
- un numero di traccia ripetuto in testa al titolo («03 - Titolo», «03. Titolo», «03_Titolo») tolto quando coincide con il numero di traccia del brano e resta un titolo con almeno una lettera («7 Seconds» e «2.0» restano).

La normalizzazione non cambia l'ordine né il numero dei brani di un album e non riunisce album diversi: il raggruppamento degli album resta quello della libreria di sistema. Spegnendo l'interruttore e risincronizzando la libreria tornano i valori dei file. L'editor dei tag mostra sempre i valori del file. Il costo è misurato: la normalizzazione di 10.000 brani richiede meno di un secondo su un telefono recente. Accettazione: due grafie dello stesso artista compaiono come un solo artista; «Titolo (feat. X)» e «Titolo (ft. X)» sono uniformati; i test di VER-007 passano.

#### PB-047 · Strumenti e librerie all'ultima versione stabile

Stato: pianificato
Fonte: decisione del PO del 09/12/2026 (DEC-008); richiesta del PO del 12/12/2026 («aggiorniamo allo stato dell'arte»)
Specifica: nessuna
Verifica: VER-001, VER-009

Gradle, Android Gradle Plugin, Kotlin e ogni libreria dichiarata o arrivata come dipendenza diretta di una libreria usata (OkHttp, Okio) sono all'ultima versione stabile pubblicata alla data dell'intervento, dichiarata nel catalogo `gradle/libs.versions.toml`. Una versione più vecchia resta solo con il motivo scritto accanto. Accettazione: il confronto di VER-009 con Maven Central, Google Maven e Gradle non trova versioni stabili più recenti, salvo quelle motivate.

#### PB-048 · Nessuna libreria abbandonata e nessun Jetifier

Stato: pianificato
Fonte: richiesta del PO del 12/12/2026 («abbandoniamo le librerie deprecate/abbandonate e sostituiamole con le attuali»); DEC-015, che supera DEC-009
Specifica: SPEC-UI-02
Verifica: VER-001, VER-009, VER-010

Le librerie non più mantenute (material-dialogs 0.9.6, app-theme-helper, RecyclerView-FastScroll, SeekArc, AndroidSlidingUpPanel, android-observablescrollview, advrecyclerview, material-intro, materialprogressbar, Markwon, percentlayout, il fork di jaudiotagger da JitPack) sono sostituite secondo DEC-015 da componenti AndroidX e Material mantenuti, da librerie mantenute o da codice di TrackTwo. Il repository JitPack non è più usato; Jetifier è spento. Le funzioni restano tutte (PB-017). Accettazione: VER-009 non trova librerie dell'elenco, JitPack né Jetifier; VER-010 senza regressioni.

#### PB-049 · Copertine nella cartella dell'album con l'accesso concesso dall'utente

Stato: pianificato
Fonte: PB-016 (niente `READ_MEDIA_IMAGES`); PROC-07 (nessuna funzione persa); DEC-017
Specifica: nessuna
Verifica: VER-001, VER-010

Le immagini `cover`, `album` e `folder` (`.jpg`, `.jpeg`, `.png`) nella cartella dell'album restano usate come copertina. Da Android 13 l'app le legge tramite una cartella della musica scelta una volta dall'utente nelle impostazioni (accesso di sistema alle cartelle, persistente), senza permesso sulle immagini; fino ad Android 12 continua a leggerle direttamente. Senza cartella concessa queste immagini non si leggono e l'impostazione lo spiega. Accettazione: con la cartella concessa un album con solo `cover.jpg` mostra la copertina.

#### PB-050 · Progetto open source pubblico

Stato: pianificato
Fonte: indicazione del PO del 12/12/2026 («è repo pubblico. resta un progetto open source aggiungi/correggi anche readme. gitignore e licenza. cita vinyl come fork, ma spiega che sta evolvendo»); DEC-004
Specifica: nessuna
Verifica: VER-002, VER-003

Il repository pubblico `rorenzo/TrackTwo` ha un README per chi arriva da fuori (che cos'è TrackTwo, che nasce come fork di Vinyl Music Player e da lì evolve con funzioni proprie, come si compila, come si contribuisce, licenza), la licenza GPLv3 completa con l'avviso di copyright delle modifiche di TrackTwo, un `.gitignore` che esclude prodotti di build, chiavi e configurazioni locali, e un'informativa sulla privacy di TrackTwo che dice quali dati vanno a quali servizi. Accettazione: l'ispezione di VER-002 trova questi contenuti; VER-003 non trova chiavi né file esclusi nell'indice.

#### PB-051 · Riproduzione con Media3

Stato: proposto
Fonte: domanda del PO del 12/12/2026 («il passaggio media3 conviene? serve?»); DEC-016
Specifica: nessuna
Verifica: VER-001, VER-011

Il lettore usa Media3 (ExoPlayer e `MediaSession`/`MediaLibraryService`) al posto di `MediaPlayer` della piattaforma e di `androidx.media`. Fine del brano segnalata dal lettore stesso anche in offload, riproduzione senza pause fra brani consecutivi, ReplayGain, notifica e Android Auto conservano il comportamento attuale. Accettazione: VER-011 senza regressioni e senza il rilevamento di riserva di PB-021.

Note:
- in attesa della decisione del PO (DEC-016).
