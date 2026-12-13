# Decisioni di TrackTwo

Registro unico delle decisioni (processo comune §5.6): prima le aperte, poi le prese, superate o annullate. Nessuna si cancella. DEC-001…DEC-011 vengono dal piano v0.2 del 09/12/2026, quando il prodotto si chiamava ancora pianoB ([archivio](../archivio/piano-pianob.md)), con gli stessi identificativi.

Ultimo assegnato: DEC-028

## Aperte

### DEC-016 · Passaggio a Media3

Stato: aperta
Chi decide: PO
Descrizione: la riproduzione usa ancora `MediaPlayer` della piattaforma e `androidx.media` (`MediaSessionCompat`, `MediaBrowserServiceCompat`), che Google tiene solo in manutenzione: le novità di sessione, notifica e Android Auto arrivano in Media3. Non è necessario per Android 16 né per Google Play, ma i difetti più costosi di TrackTwo vengono da `MediaPlayer`: la fine del brano non segnalata in offload (PB-021, rilevamento di riserva con l'orologio), le pause fra brani consecutivi e la diversità dei decodificatori fra telefoni.
Opzioni e impatti: (1) **passare a Media3 in un intervento dedicato**, dopo che il PO ha provato in auto la versione con le librerie nuove (VER-011): servizio, lettore, notifica, sessione e albero di Android Auto riscritti (circa 3–5 giorni di sviluppo), una prova in auto completa, il rilevamento di riserva di PB-021 non serve più, riproduzione senza pause e stessi decodificatori su tutti i telefoni; (2) **restare su `MediaPlayer`**: nessun lavoro ora, ma il rilevamento di riserva resta e ogni nuova funzione di riproduzione costa di più; raccomandazione: (1), come intervento successivo a questo, per non sommare nella stessa prova in auto le librerie nuove e il lettore nuovo.
Prossimo passo: risposta del PO; se sì, PB-051 diventa pianificato.
Elementi toccati: PB-021, PB-051

### DEC-005 · Dati da migrare da Vinyl DEBUG

Stato: aperta
Chi decide: PO
Descrizione: playlist e impostazioni hanno una via di migrazione; cronologia, conteggi e preferiti no.
Opzioni e impatti: (1) solo playlist e impostazioni: circa mezza giornata, verifica compresa; (2) anche cronologia e conteggi: serve una funzione di importazione dei database, circa una giornata in più; raccomandazione: (1).
Prossimo passo: risposta del PO prima della migrazione (PB-040).
Elementi toccati: PB-040

### DEC-006 · Modo di pubblicazione su Play

Stato: aperta
Chi decide: PO
Descrizione: come arriva l'AAB nella traccia di test interno.
Opzioni e impatti: (1) a mano: build locale e caricamento dalla console, nessuna credenziale lascia la macchina; (2) GitHub Actions con un account di servizio di Play: chiave di caricamento e credenziale su GitHub, che richiedono una decisione del PO (processo §5.8); raccomandazione: (1), con il flusso CI solo per build e test.
Prossimo passo: risposta del PO prima della pubblicazione (PB-006).
Elementi toccati: PB-006

### DEC-007 · Namespace Java invariato

Stato: aperta
Chi decide: sviluppo
Descrizione: cambiare `applicationId` non richiede di rinominare i package Java.
Opzioni e impatti: (1) tenere `com.poupa.vinylmusicplayer`: differenze minime e correzioni del progetto originale ancora applicabili; (2) rinominare: modifica centinaia di file e chiude la strada alle correzioni dell'originale; raccomandazione: (1).
Prossimo passo: confermare con la revisione indipendente.
Elementi toccati: PB-001

## Prese

### DEC-028 · Crediti: manutentori e autore di Vinyl, non i contributori

Stato: presa il 13/12/2026
Chi decide: PO
Descrizione: i crediti della schermata Informazioni elencavano manutentori e contributori di Vinyl e i ringraziamenti del progetto d'origine (autore di Phonograph, icona, illustrazione per Play, design di pagine), che non riguardano TrackTwo: l'icona di TrackTwo è propria. Il CHANGELOG mostrato dall'app riportava la storia delle versioni di Vinyl con i loro contributori.
Opzioni e impatti: togliere i crediti non richiesti dalla licenza: la GPLv3 chiede di conservare gli avvisi di copyright nei file e di dichiarare le modifiche con la data, che restano (README, `LICENSE.txt`, intestazioni e annotazioni `@author` del codice d'origine).
Decisione e motivo: il PO, 13/12/2026: «tutti i ringraziamenti dopo vi-traccia non hanno senso. noi non usiamo l'icona di vinyl, la nostra è nostra. lascia solo l'autore di vinyl (scrivendo che è l'autore di vinyl)»; «anche i contributori di vinyl li puoi togliere. lascia solo i manutentori di vinyl, i contributori via. ovviamente sia dalla pagina informazioni che dagli altri documenti». L'«autore originale» dei ringraziamenti era Karim Abou Zeid, autore di Phonograph; l'autore di Vinyl Music Player è Adrien Poupa, che resta come tale. Il CHANGELOG si ferma alla 1.11.1 e rimanda al repository di Vinyl per le versioni precedenti.
Elementi toccati: PB-004, SPEC-UI-03

### DEC-027 · Nessun indirizzo e-mail né percorso locale nel repository pubblico

Stato: presa il 13/12/2026
Chi decide: PO
Descrizione: dopo DEC-025 l'indirizzo e-mail del PO restava nel link PayPal (README, pulsante Sponsor di GitHub, schermata Informazioni) e come autore di ogni commit; quattro commit vecchi contenevano percorsi della postazione di sviluppo.
Opzioni e impatti: (1) lasciare tutto: nessun lavoro, indirizzo e percorsi pubblici; (2) link PayPal.me senza indirizzo, autore dei commit con l'indirizzo anonimo di GitHub, storia riscritta di nuovo senza indirizzo e percorsi: tutti gli identificativi cambiano un'altra volta (tabella in `docs/archivio/storia-riscritta-dec025.md`) e serve un altro push forzato.
Decisione e motivo: (2). Il PO, 13/12/2026: «riscrivi la storia con l'indirizzo anonimo di GitHub https://paypal.me/roreapak». Le citazioni dei commit nei documenti e nei rapporti seguono gli identificativi nuovi; il contenuto del codice di ogni commit resta lo stesso, salvo il link PayPal.
Elementi toccati: PB-050, PB-057

### DEC-026 · Album scritti in due modi riuniti; nessuna scritta «prova»; Vi-Traccia

Stato: presa il 13/12/2026
Chi decide: PO
Descrizione: tre punti emersi dopo la revisione del 13/12/2026. (a) La libreria d'origine riunisce gli album con lo stesso nome e lo stesso artista principale; dopo la pulizia dei nomi (PB-046) anche due album che differiscono solo per spazi o caratteri invisibili diventano uno, mentre PB-046 diceva che la normalizzazione non riunisce album diversi. (b) La variante installata a mano mostrava ancora «prova» nel nome della versione, nell'identificativo, nei comandi di build e nei documenti pubblici. (c) Il nome del servizio di streaming si scrive Vi-Traccia.
Opzioni e impatti: (a) tenere il comportamento e correggere il requisito, oppure raggruppare con il nome letto dal file; (b) togliere «prova» solo dalla versione, oppure rinominare la variante: la seconda cambia l'identificativo, quindi sul telefono la variante va reinstallata e il collegamento streaming reinserito; (c) solo testi: classi, pacchetto Java e chiavi salvate restano, perché un cambio delle chiavi farebbe perdere i collegamenti configurati.
Decisione e motivo: il PO, 13/12/2026: (a) «tieni il comportamento, aggiorna il requisito»; (b) «compare ancora la scritta prova. qui e li. eliminala»: variante `dev` (`com.smallsnap.tracktwo.dev`, comandi `assembleDevDebug` e simili), versione `1.0.0+<commit>.<ora>`; (c) «Vi-Traccia aggiorna ovunque come è scritto nel readme»: testi dell'app, documenti e messaggi. I rapporti e il diario già scritti non si riscrivono.
Elementi toccati: PB-008, PB-046, PB-052, SPEC-LIB-01

### DEC-025 · Storia di Vinyl nel repository pubblico

Stato: presa il 13/12/2026
Chi decide: PO
Descrizione: il repository contiene tutta la storia di Vinyl Music Player (3.364 commit fino a `c84e73d5`, 94 autori) sotto i 53 commit di TrackTwo. GitHub elenca fra i «Contributors» gli autori dei commit raggiungibili dal ramo principale: per questo mostra 71 persone di Vinyl accanto al PO, che resta il proprietario (il repository è nel suo account, solo lui ne cambia le impostazioni). Il PO, 13/12/2026: «con quale criterio i contributors di vinyl ce li portiamo dietro? siamo partiti da lì, ma non contribuiscono per ora». La storia era stata conservata nel piano dell'08/12 per l'attribuzione e per riprendere correzioni dall'originale ([archivio](../archivio/piano-pianob.md)). La GPLv3 non chiede di conservare la storia: chiede gli avvisi di copyright nei file e l'indicazione delle modifiche, che restano in ogni caso (PB-004).
Opzioni e impatti: (1) conservare la storia: nessun lavoro, attribuzione completa e `git merge` da Vinyl ancora possibile, ma i contributori di Vinyl restano nell'elenco di GitHub; (2) un solo commit iniziale «Vinyl Music Player 1.11.0, commit `c84e73d5`, GPLv3, autori nel repository originale», con sopra i commit di TrackTwo riscritti: nell'elenco resta il PO; le correzioni di Vinyl si riprendono ancora con `git cherry-pick` dal remoto `upstream`, non più con un merge; tutti gli identificativi dei commit di TrackTwo cambiano (29 citazioni nei documenti da riallineare con una tabella vecchio → nuovo) e il PO deve fare un push forzato; costo minimo ora (0 fork, 0 stelle), crescente dopo; la storia vecchia resta nelle copie già scaricate; (3) conservare la storia e spiegare la provenienza nel README: l'elenco non cambia. In ogni caso i crediti dell'app (Informazioni) nominano manutentori e contributori di Vinyl come quelli del progetto d'origine, scelta del PO dell'08/12 (PB-004), indipendente da questa decisione. La seconda persona nell'elenco dei commit recenti viene dalla riga `Co-Authored-By` dei commit scritti con l'assistente: si può togliere dai commit futuri. Raccomandazione: (2) se TrackTwo deve presentarsi come progetto proprio, da fare subito, prima che altri lo copino, insieme al consuntivo; altrimenti (1).
Decisione e motivo: (2), «opzione 2, procedi con lo squash della storia». Primo commit `a37d2c50` con il sorgente di Vinyl Music Player 1.11.0 al commit `c84e73d5` (il valore 1.11.1 scritto nella proposta era sbagliato: il sorgente a quel commit porta 1.11.0); sopra, i 55 commit di TrackTwo con lo stesso contenuto, autori e date. Il PO, lo stesso giorno: «codex e claude no nei coworker»: tolte le righe `Co-Authored-By` dai commit riscritti e da quelli futuri; «mettilo nel readme che alcune parti del codice sono state riviste con codex e claude»: il README lo dice. Identificativi vecchi e nuovi nella [tabella](../archivio/storia-riscritta-dec025.md), citazioni dei documenti riallineate; la storia precedente resta solo in un ramo locale di sicurezza, mai pubblicato. Il push forzato lo fa il PO.
Elementi toccati: PB-004, PB-050

### DEC-021 · Vi-Traccia in streaming con cache del successivo e ricerca

Stato: presa il 12/12/2026
Chi decide: PO
Descrizione: il PO richiede l'accesso alla libreria Vi-Traccia tramite API, ampliando il precedente perimetro solo locale di TrackTwo.
Opzioni e impatti: (1) streaming con precaricamento temporaneo; (2) download permanenti nella libreria locale; (3) entrambi. La prima richiede una sorgente remota nel lettore e una cache privata, senza modificare i file musicali dell'utente.
Decisione e motivo: (1), «streaming con accesso predittivo (scarica in cache la successiva)»; «ovviamente anche la ricerca». URL e credenziali configurabili nelle impostazioni. Il PO chiede di ricavare le informazioni mancanti provando l'istanza e poi implementare end to end. Le prove esterne impedite dai 502 del servizio restano distinte da quelle controllate del client. Il passaggio a Media3 non è implicito nella richiesta e rimane DEC-016.
Elementi toccati: PB-052, PB-053, PB-054, SPEC-VIT-01


### DEC-020 · Nome TrackTwo e identificativo com.smallsnap.tracktwo

Stato: presa il 12/12/2026
Chi decide: PO
Descrizione: il prodotto nato come pianoB cambia nome prima della prima pubblicazione.
Opzioni e impatti: (1) tenere pianoB; (2) TrackTwo con `com.smallsnap.tracktwo`: nessuna versione è ancora su Play, quindi l'identificativo si cambia senza perdere installazioni né recensioni; la variante di prova già installata a mano diventa un'altra app; il logo resta lo stesso; raccomandazione: nessuna, scelta del PO.
Decisione e motivo: (2), «cambiamo nome, e nome pacchetto TrackTwo. com.smallsnap.tracktwo. stesso logo. poi adegua. io cambio il repo». Gli identificativi dei requisiti restano `PB-…` e il namespace Java resta quello di Vinyl (DEC-007); il repository diventa `rorenzo/TrackTwo`, rinominato dal PO. Lo stesso giorno il PO ha indicato il payoff «Your music. Nothing less!» (prima «Your music. Nothing more.», poi «anzi: Your music. Nothing less!»), usato nel README, nella schermata Informazioni e nella scheda di Play.
Elementi toccati: PB-001, PB-002, PB-003, PB-004, PB-005, PB-008, PB-050

### DEC-012 · Normalizzazione nella libreria dell'app, non nei file

Stato: presa il 12/12/2026
Chi decide: sviluppo
Descrizione: il PO ha chiesto di normalizzare artisti, album e titoli all'importazione «nei tag se non richiede troppo lavoro e appesantimento dell'app».
Opzioni e impatti: (1) scrivere i valori normalizzati nei file a ogni importazione: serve il permesso di scrittura su tutta la musica (accesso di sistema alle cartelle o richiesta di modifica per ogni gruppo di file), si riscrivono migliaia di file con rischio di danni e di nuove scansioni, e la modifica non si annulla; (2) normalizzare nella libreria di TrackTwo al momento dell'importazione: nessun permesso in più, costo di pochi millisecondi per mille brani, reversibile spegnendo l'interruttore; i file restano come sono e l'editor dei tag continua a scriverli su richiesta; raccomandazione: (2).
Decisione e motivo: (2). La scrittura nei file non soddisfa la condizione posta dal PO (lavoro e peso contenuti) e rende irreversibile un errore della normalizzazione.
Elementi toccati: PB-046, SPEC-LIB-01

### DEC-013 · LRCLIB come servizio dei testi

Stato: presa il 12/12/2026
Chi decide: sviluppo
Descrizione: serve un servizio di testi aperto, senza chiave, con testi sincronizzati.
Opzioni e impatti: (1) LRCLIB: aperto, gratuito, senza chiave né account, testi semplici e sincronizzati (LRC), ricerca per titolo, artista, album e durata, chiede solo di identificarsi; (2) servizi commerciali (Musixmatch, Genius): chiave, condizioni restrittive, niente sincronizzati senza contratto; raccomandazione: (1).
Decisione e motivo: (1), l'unico servizio aperto con testi sincronizzati e senza chiave.
Elementi toccati: PB-042, IF-08, SPEC-INFO-01

### DEC-014 · Immagini degli artisti da Wikimedia Commons

Stato: presa il 12/12/2026
Chi decide: PO
Descrizione: Deezer non è un servizio aperto; il PO ha chiesto di sostituirlo «se possiamo».
Opzioni e impatti: (1) Wikidata (P18) e Wikimedia Commons: aperti, con autore e licenza di ogni immagine, ma coprono meno artisti; (2) TheAudioDB o fanart.tv: più immagini, ma con chiave; (3) tenere Deezer; raccomandazione: (1).
Decisione e motivo: (1), su indicazione del PO del 12/12/2026; la copertura minore è accettata e dichiarata in PB-045.
Elementi toccati: PB-045, IF-07, IF-09, SPEC-INFO-01

### DEC-015 · Sostituti delle librerie abbandonate

Stato: presa il 12/12/2026
Chi decide: sviluppo
Descrizione: il PO ha chiesto di sostituire tutte le librerie abbandonate con quelle attuali (PB-048); per ognuna va scelto il sostituto.
Opzioni e impatti: per libreria, il sostituto mantenuto con il minimo di cambi visibili: material-dialogs → `MaterialAlertDialogBuilder` di Material Components, con un selettore dei colori di TrackTwo; app-theme-helper → codice di TrackTwo per i colori scelti dall'utente (primario e accento) sopra i temi Material; RecyclerView-FastScroll → `me.zhanghai.android.fastscroll`; SeekArc → `Slider` di Material; AndroidSlidingUpPanel → `BottomSheetBehavior` di Material; android-observablescrollview → `RecyclerView.OnScrollListener`; advrecyclerview → `ItemTouchHelper` di AndroidX; material-intro → `ViewPager2`; materialprogressbar → indicatori di avanzamento di Material; Markwon → commonmark-java con la resa HTML di Android; percentlayout → `ConstraintLayout`; fork di jaudiotagger → TagLib (`io.github.kyant0:taglib`, mantenuta, su Maven Central); raccomandazione: questi sostituti.
Decisione e motivo: i sostituti elencati: sono mantenuti, già nelle dipendenze o piccoli, e non cambiano l'aspetto dell'app oltre il necessario. Il passaggio a Material 3 con i colori dinamici di Android resta una proposta separata: cambierebbe l'aspetto di tutte le schermate.
Elementi toccati: PB-017, PB-048, SPEC-UI-02

### DEC-017 · Copertine nella cartella senza permesso sulle immagini

Stato: presa il 12/12/2026
Chi decide: sviluppo
Descrizione: togliere `READ_MEDIA_IMAGES` (PB-016) impedisce da Android 13 di leggere `cover.jpg` nella cartella dell'album; PB-016 chiede di portare la scelta al PO se si perde una funzione.
Opzioni e impatti: (1) chiedere all'utente una volta la cartella della musica con l'accesso di sistema alle cartelle e leggere le immagini da lì: nessun permesso sulle immagini, funzione conservata, un passo in più nelle impostazioni; (2) tenere `READ_MEDIA_IMAGES`: Play lo ammette solo per le app il cui scopo principale è accedere alle foto, quindi TrackTwo rischia il rifiuto; (3) rinunciare alle immagini nella cartella: funzione persa; raccomandazione: (1).
Decisione e motivo: (1): la funzione resta, senza permessi che Play non ammette; non serve una decisione del PO perché nessuna funzione si perde.
Elementi toccati: PB-016, PB-049

### DEC-018 · Controllo dei collegamenti scritto per TrackTwo

Stato: presa il 12/12/2026
Chi decide: sviluppo
Descrizione: il piano prevedeva di copiare il controllo dei collegamenti già in uso negli altri progetti del PO.
Opzioni e impatti: (1) copiarlo: è codice con licenza proprietaria, incompatibile con un repository pubblico GPLv3; (2) scriverne uno per TrackTwo dal modello del processo (Appendice A), con licenza GPLv3; raccomandazione: (2).
Decisione e motivo: (2), per la licenza.
Elementi toccati: VER-004

### DEC-019 · README in italiano con una sintesi in inglese

Stato: presa il 12/12/2026
Chi decide: sviluppo
Descrizione: i documenti sono in italiano (PROC-16), ma il repository è pubblico e chi arriva da GitHub legge di solito l'inglese.
Opzioni e impatti: (1) tutto in italiano; (2) README in inglese, in contrasto con PROC-16; (3) README in italiano con una sezione iniziale in inglese che dice che cos'è TrackTwo, come si compila e la licenza; raccomandazione: (3).
Decisione e motivo: (3): rispetta PROC-16 e rende il progetto comprensibile da fuori.
Elementi toccati: PB-050

### DEC-004 · Visibilità del repository su GitHub

Stato: presa il 12/12/2026
Chi decide: PO
Descrizione: la GPLv3 obbliga a offrire il sorgente a chi riceve l'app.
Opzioni e impatti: (1) pubblico: obbligo soddisfatto per chiunque; (2) privato: basta se l'unico tester è il PO, ma con altri tester il sorgente va dato a ciascuno; in entrambi i casi chiavi e password non entrano nel repository (PROC-10); raccomandazione: (1).
Decisione e motivo: (1). Il PO ha creato il repository pubblico `rorenzo/TrackTwo` il 12/12/2026: «è repo pubblico. resta un progetto open source».
Elementi toccati: PB-004, PB-050

### DEC-011 · Last.fm sostituito

Stato: presa il 09/12/2026
Chi decide: PO
Descrizione: Last.fm è diventato a pagamento; il PO ha chiesto se si potesse continuare con la chiave di Vinyl, poi ha deciso: «in TrackTwo sostituiamo last.fm con ListenBrainz».
Opzioni e impatti: (1) chiave di Vinyl: intestata al progetto Vinyl, le condizioni d'uso di Last.fm non ammettono la chiave di un altro, una revoca colpirebbe entrambe le app; (2) ListenBrainz con MusicBrainz e Wikipedia: nessuna chiave, servizi aperti; (3) togliere biografie e copertine: perdita di funzioni; raccomandazione: (2).
Decisione e motivo: (2). L'invio degli ascolti a ListenBrainz (scrobbling con il token dell'utente) è una funzione nuova, non chiesta: resta una proposta.
Elementi toccati: PB-030, SPEC-INFO-01
Applicata in: `2bc993eb`

### DEC-010 · Lingue dell'interfaccia

Stato: presa il 09/12/2026
Chi decide: PO
Descrizione: Vinyl ha molte traduzioni, e il nome del prodotto va cambiato in ciascuna.
Opzioni e impatti: (1) tenerle tutte: la sostituzione è meccanica; (2) solo italiano e inglese: meno file, ma lingue perse; raccomandazione: (1).
Decisione e motivo: (1).
Elementi toccati: PB-002
Applicata in: `1a6cc565`

### DEC-008 · Strumenti di build per API 36

Stato: presa il 09/12/2026
Chi decide: sviluppo
Descrizione: AGP 8.4 non supporta `compileSdk 36`.
Opzioni e impatti: (1) l'ultima AGP 8.x con Kotlin 2.x e KSP al posto di `kapt`: salto minore; (2) AGP 9, nuova DSL e Kotlin integrato: salto maggiore; raccomandazione iniziale: (1).
Decisione e motivo: (2) su indicazione del PO del 09/12/2026 («aggiorna librerie e configurazione allo stato dell'arte»): AGP 9.5.3 con Kotlin integrato, Gradle 9.9.3, Kotlin 2.5.0. Glide resta con il processore Java: il suo KSP non supporta l'API generata.
Elementi toccati: PB-010, PB-047
Applicata in: `60399eea`

### DEC-003 · Numero di versione iniziale

Stato: presa il 09/12/2026
Chi decide: PO
Descrizione: TrackTwo è un'app nuova su Play, quindi il `versionCode` può ripartire.
Opzioni e impatti: (1) 1.0.0 (`versionCode` 1), con «basata su Vinyl 1.11.0» nelle Informazioni; (2) proseguire da 1.11.x: legame più chiaro con Vinyl, ma confonde le due app; raccomandazione: (1).
Decisione e motivo: (1).
Elementi toccati: PB-004, PB-006
Applicata in: `1a6cc565`

### DEC-002 · Versione minima di Android

Stato: presa il 09/12/2026
Chi decide: PO
Descrizione: Vinyl aveva `minSdk 19`; le librerie AndroidX recenti richiedono 21 o più, e ogni versione supportata in più è codice da mantenere e provare.
Opzioni e impatti: (1) 21, minimo per le librerie; (2) 26, Android 8: toglie i rami per le versioni precedenti a Oreo; (3) 29, Android 10: un solo modello di archiviazione, ma esclude telefoni ancora in uso; raccomandazione: (2).
Decisione e motivo: (2), 26.
Elementi toccati: PB-011
Applicata in: `60399eea`

### DEC-001 · Logo di TrackTwo

Stato: presa il 09/12/2026
Chi decide: PO
Descrizione: approvare il logo proposto (musicassetta con il lato B sostituito da un disco rigido) o chiederne un altro.
Opzioni e impatti: (1) approvarlo e rifinire icona di notifica e zona sicura; (2) chiedere modifiche; (3) un'altra idea; raccomandazione: (1).
Decisione e motivo: (1), «nuovo logo».
Elementi toccati: PB-003
Applicata in: `1a6cc565`

## Superate

### DEC-009 · Librerie non più mantenute

Stato: superata
Motivo: il PO ha chiesto il 12/12/2026 di sostituirle tutte («abbandoniamo le librerie deprecate/abbandonate e sostituiamole con le attuali»); la scelta dei sostituti è DEC-015.
Commit di archiviazione: 20bdc58f (ultimo commit in cui era attiva, nel piano)
Successore: DEC-015
Chi decide: sviluppo
Descrizione: alcune librerie erano ferme da anni e arrivavano da JitPack; il 09/12/2026 era stata applicata la seconda opzione (sostituire solo quelle che si rompono).
Opzioni e impatti: (1) sostituirle tutte; (2) sostituire solo quelle che si rompono con API 36 e includere nel repository quelle a rischio di sparire da JitPack; raccomandazione di allora: (2).
Elementi toccati: PB-048

### DEC-022 · Servizio streaming generico e due protocolli

Stato: presa il 13/12/2026
Chi decide: PO
Descrizione: il collegamento inizialmente dedicato a Vi-Traccia diventa un collegamento streaming configurabile con Vi-Traccia o Subsonic.
Opzioni e impatti: rilevamento dalla risposta di autenticazione può confondere credenziali errate con protocollo errato; il riconoscimento non autenticato della superficie Vi-Traccia evita questo errore.
Decisione e motivo: riconoscere Vi-Traccia dalle tre route caratteristiche in OpenAPI; altrimenti verificare Subsonic con ping e catalogo. Non salvare una configurazione fallita. Subsonic usa token/salt; solo errore 41 abilita p=enc: su HTTPS, solo errore 30 riduce la versione a 1.13.0. Gli errori di password non cambiano protocollo. Classe, scheme dei riferimenti e archivio Vi-Traccia conservano i nomi interni per compatibilità; UX e client condiviso sono generici.
Elementi toccati: PB-052, PB-053, PB-054, PB-055, PB-056, SPEC-VIT-01, IF-14, IF-15

### DEC-023 · Android Auto e ricerca vocale per entrambe le librerie

Stato: presa il 13/12/2026
Chi decide: PO
Descrizione: catalogo esterno e azioni dell'assistente disponibili tramite il servizio multimediale anche con UI chiusa.
Opzioni e impatti: una richiesta generica può identificare contenuti in entrambe le librerie; serve una precedenza ripetibile.
Decisione e motivo: sorgente corrente per prima, poi altra sorgente se non trova risultati; senza sorgente corrente si parte dal locale. Vincoli strutturati artista/album/titolo combinati con AND; richieste generiche provano titolo esatto, artista, album, termini. L'artista remoto produce una coda degli album, deduplicata e senza altri artisti delle compilation. Pausa o nuova scelta invalida e annulla solo le chiamate della selezione precedente, senza interrompere richieste audio estranee. Le firme dei chiamanti del browser restano controllate. Il nome visibile è TrackTwo; flavor prova, applicationId e firma restano compatibili.
Elementi toccati: PB-008, PB-020, PB-058, SPEC-VIT-01, SPEC-UI-03, IF-01

### DEC-024 · Layout verificati anche su emulatore; sostegno nell'app e su GitHub

Stato: presa il 13/12/2026
Chi decide: PO
Descrizione: richiesta di collaudo locale dei layout e documentazione sempre allineata; PayPal anche in README/GitHub.
Opzioni e impatti: senza accelerazione hardware l'emulatore è lento, ma la prova resta possibile; il collaudo con l'assistente e un'auto resta distinto.
Decisione e motivo: eliminata l'esclusione dei test su emulatore. VER-019 prevede catture, gerarchia e controlli su schermo stretto, rotazione e caratteri grandi; si registrano configurazione, risultati e impedimenti effettivi. Informazioni con titolo/motto adattivi, testo breve, miglioramenti e crediti. Buy me a beer apre un link PayPal senza importo e senza transazione nell'app; stesso destinatario nel badge README e in .github/FUNDING.yml.
Elementi toccati: PB-002, PB-004, PB-057, SPEC-UI-03, VER-019
