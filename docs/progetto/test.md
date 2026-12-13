# Verifica e validazione di TrackTwo

Procedure di verifica e di validazione (processo comune §5.4). VER-001…VER-013 vengono dal piano v0.2 del 09/12/2026, quando il prodotto si chiamava ancora pianoB ([archivio](../archivio/piano-pianob.md)), con gli stessi identificativi.

Ultimo assegnato: VER-019

Ambiente di sviluppo: Linux con JDK 17 o successivo, SDK Android con la piattaforma 37, Python 3; prove dell’interfaccia anche su emulatore locale (VER-019), con rendering software se manca l'accelerazione hardware; collaudo su telefono e auto conservato come verifica distinta.

Le prove eseguite nel checkout il 13/12/2026 sono descritte nella [nota di verifica locale](verifica-streaming-20261213.md). I campi Ultimo esito attendono il rapporto formale associato al commit; non escludono né annullano le prove locali su emulatore registrate nella nota.

## Fase di sviluppo

### VER-001 · Build, test di unità e lint

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-001, PB-006, PB-008, PB-010, PB-011, PB-012, PB-013, PB-016, PB-017, PB-020, PB-021, PB-022, PB-023, PB-030, PB-041, PB-042, PB-043, PB-044, PB-045, PB-046, PB-047, PB-048, PB-049, PB-051, PB-052, PB-053, PB-054, PB-055, PB-056, PB-057, PB-058
Come: `./gradlew testProvaDebugUnitTest lintProvaDebug assembleProvaDebug assembleProvaRelease bundlePlayRelease`; con AGP 9 i test di unità si creano solo per il tipo di build dei test (debug)
Dove: tutti i test sotto `app/src/test/java/`
Criterio: build riuscite, nessun test fallito o saltato senza motivo, nessun rilievo di lint nuovo rispetto a `app/lint-baseline.xml` con gravità errore
Ultimo esito: RAP-20261213-1

### VER-002 · Ispezione di nome, logo, avvisi, rimandi e documenti pubblici

Scopo: verifica
Fase: sviluppo
Metodo: ispezione; manuale
Requisiti: PB-002, PB-003, PB-004, PB-005, PB-050, PB-057
Come: `python3 -I script/verifica-repository.py nomi` (cerca «Vinyl» e gli URL di Vinyl nelle risorse e nel codice fuori dai crediti, dalle licenze e dalla storia delle versioni); poi lettura di README, `LICENSE.txt`, `PRIVACY.md`, schermata Informazioni e icone in `docs/grafica/`
Dove: `script/verifica-repository.py`
Criterio: lo script non trova occorrenze fuori dalle eccezioni; l'ispezione trova gli avvisi di PB-004 e i contenuti di PB-050
Ultimo esito: RAP-20261213-1

### VER-003 · Nessuna chiave né file riservato nel repository

Scopo: verifica
Fase: sviluppo
Metodo: analisi; automatica
Requisiti: PB-030, PB-045, PB-050, PB-052, PB-055
Come: `python3 -I script/verifica-repository.py segreti`
Dove: `script/verifica-repository.py`
Criterio: nessun file di chiavi (`.jks`, `.keystore`, `upload-keystore.properties`), nessuna chiave API riconoscibile e nessun file escluso da `.gitignore` nell'indice di Git
Ultimo esito: RAP-20261213-1

### VER-004 · Controllo dei collegamenti del processo

Scopo: verifica
Fase: sviluppo
Metodo: analisi; automatica
Requisiti: nessuno: scopo tecnico, controllo dei collegamenti del processo comune (§6.2), con i propri test
Come: `python3 -I script/tracciabilita.py --check` e `python3 -I -m unittest discover -s script/tests`
Dove: `script/tracciabilita.py`, `script/tests/test_tracciabilita.py`
Criterio: nessun errore e nessuna lacuna non dichiarata o non più esistente; test del controllo superati
Ultimo esito: RAP-20261213-1

### VER-005 · Contratti delle API HTTP usate

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-030, PB-042, PB-043, PB-044, PB-045
Interfacce: IF-02, IF-03, IF-04, IF-05, IF-06, IF-08, IF-09, IF-15
Come: `./gradlew testProvaDebugUnitTest --tests '*ApiContractTest'`
Dove: `app/src/test/java/com/poupa/vinylmusicplayer/musicinfo/ApiContractTest.java`
Criterio: ogni file OpenAPI è valido nel suo formato (versione 3.x, `info.version`, percorsi e parametri); ogni operazione delle interfacce Retrofit ha nel contratto lo stesso metodo, percorso e parametri di interrogazione; ogni URL costruito dal codice corrisponde a un'operazione del contratto; i contratti sono ingressi dichiarati del task di test, quindi una loro modifica rifà la verifica (provato alterando un parametro di LRCLIB: il test fallisce)
Ultimo esito: RAP-20261213-1

### VER-006 · Test di unità dei servizi online

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-030, PB-041, PB-042, PB-043, PB-044, PB-045
Come: `./gradlew testProvaDebugUnitTest --tests 'com.poupa.vinylmusicplayer.musicinfo.*'`
Dove: `app/src/test/java/com/poupa/vinylmusicplayer/musicinfo/`
Criterio: tutti i test superati; coprono le scelte di SPEC-INFO-01 (identificazione, durata, lingua, testi sincronizzati e strumentali, credito delle immagini, interruttori e rete)
Ultimo esito: RAP-20261213-1

### VER-007 · Test di unità della normalizzazione

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-046
Come: `./gradlew testProvaDebugUnitTest --tests 'com.poupa.vinylmusicplayer.discog.tagging.*'`
Dove: `app/src/test/java/com/poupa/vinylmusicplayer/discog/tagging/NameNormalizerTest.java`
Criterio: tutti i test superati; coprono le regole di SPEC-LIB-01, i casi da non toccare («Aftermath», «Simon & Garfunkel») e il tempo per 10.000 brani sotto il secondo sulla macchina di build
Ultimo esito: RAP-20261213-1

### VER-008 · Albero di navigazione per Android Auto

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-020, PB-023, PB-058
Interfacce: IF-01, IF-10, IF-11
Come: `./gradlew testProvaDebugUnitTest --tests '*BrowsableMediaIDHelperTest' --tests '*DiscographyOrphanCleanupTest'`, poi lettura delle specifiche di interfaccia contro i nomi delle azioni e degli identificativi nel codice
Dove: `app/src/test/java/com/poupa/vinylmusicplayer/service/BrowsableMediaIDHelperTest.java`, `app/src/test/java/com/poupa/vinylmusicplayer/discog/DiscographyOrphanCleanupTest.java`
Criterio: test superati; identificativi dei nodi, azioni e chiavi degli avvisi nel codice uguali a quelli delle specifiche di interfaccia
Ultimo esito: RAP-20261213-1

### VER-009 · Dipendenze aggiornate e mantenute

Scopo: verifica
Fase: sviluppo
Metodo: analisi; automatica
Requisiti: PB-047, PB-048
Come: `python3 -I script/verifica-repository.py dipendenze` (senza rete: nessuna libreria abbandonata dell'elenco di PB-048, nessun repository JitPack, Jetifier spento); `python3 -I script/verifica-repository.py dipendenze --rete` (confronto delle versioni del catalogo e del wrapper di Gradle con l'ultima stabile pubblicata)
Dove: `script/verifica-repository.py`
Criterio: nessuna libreria vietata, nessun JitPack, Jetifier spento; con la rete, nessuna versione stabile più recente senza motivo scritto nel catalogo
Ultimo esito: RAP-20261213-1

### VER-018 · Subsonic, cronologia e ricerca vocale comune

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-055, PB-056, PB-058
Interfacce: IF-01, IF-15
Come: `./gradlew testProvaDebugUnitTest --tests '*SubsonicIntegrationTest' --tests '*StreamingBehaviorTest'`
Dove: `app/src/test/java/com/poupa/vinylmusicplayer/vitraccia/SubsonicIntegrationTest.java`, `app/src/test/java/com/poupa/vinylmusicplayer/vitraccia/StreamingBehaviorTest.java`
Criterio: token/salt UTF-8 e nonce distinti, fallback solo errori 30/41, codice 40 senza recupero, ID3/pagine/query corretti, media raw/Range e cache riaperta offline, rifiuto redirect/errori JSON/XML, chiamate coerenti con IF-15; Back ripristina risultati/query/ancora, stato serializzato senza catalogo; U2 senza extras, vincoli AND, deduplica album/artisti, cancellazione selettiva e ID Auto con escape.
Ultimo esito: RAP-20261213-1

### VER-019 · Layout e flussi su emulatore Android locale

Scopo: verifica
Fase: sviluppo
Metodo: test, ispezione; manuale
Requisiti: PB-002, PB-004, PB-008, PB-055, PB-056, PB-057, PB-058
Interfacce: IF-12
Come: `./gradlew assembleProvaDebug assembleProvaDebugAndroidTest`, poi `python3 -I script/prova-layout-emulatore.py --serial emulator-5556`; procedura in `docs/emulatore.md`; installare APK, aprire Informazioni e impostazioni streaming, attraversare artisti/album/brani e ricerca, verificare Back, ritorno e rotazione; schermo stretto e caratteri grandi, screenshot e gerarchia UI; leggere logcat per crash. Non esiste un’esclusione preventiva dovuta alla mancanza di accelerazione hardware: provare l’emulazione software e registrare eventuali impedimenti.
Dove: `app/src/androidTest/java/com/poupa/vinylmusicplayer/LayoutSmokeInstrumentation.java`, `script/prova-layout-emulatore.py`, `script/prova-streaming-emulatore.py`, `docs/emulatore.md`; catture e rapporto in `dist/streaming-20261213/emulatore/`, esclusi da Git
Criterio: titolo, motto, testo e azioni leggibili senza tagli; contrasto dei pulsanti Informazioni almeno 4.5 sullo sfondo effettivo; controlli utilizzabili, percorso/query/scorrimento conservati; nessun crash. Registrare Android, risoluzione, densità, font scale, variante e SHA-256 APK. L’assistente Google e l’auto reale restano VER-011. Esito locale: tre layout e flusso reale del media browser/sessione superati il 13/12, con rapporti e limiti nella nota di verifica.
Ultimo esito: RAP-20261213-1

## Collaudo

### VER-016 · Sessione e streaming Vitraccia con server controllato

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-052, PB-053, PB-054, PB-055, PB-056, PB-058
Interfacce: IF-14
Come: `./gradlew testProvaDebugUnitTest --tests '*VitracciaIntegrationTest'`; il test confronta anche le chiamate effettive con il contratto riservato locale quando presente; in CI pubblica salta solo questo confronto con motivo esplicito, senza saltare i test HTTP e cache
Dove: `app/src/test/java/com/poupa/vinylmusicplayer/vitraccia/VitracciaIntegrationTest.java`
Criterio: login form e ricerca codificata correttamente, bearer e rinnovo unico anche concorrente con rotazione, nessun rinnovo per 403, letture e seek esatti con 206 e con Range ignorato, cache riaperta senza rete, cancellazione del successivo superato, quota e svuotamento, rifiuto di pagine di errore/range troncati e redirect fra origini, metadati della coda privi di credenziali, validazione dell'URL HTTPS, preparazione da sola cache senza traffico, annullamento della lettura corrente, confronto di metodi/route/query/autenticazione con il contratto locale
Ultimo esito: RAP-20261213-1

### VER-017 · Vitraccia sull'istanza e sul telefono

Scopo: validazione
Fase: collaudo
Metodo: test, dimostrazione; manuale
Requisiti: PB-052, PB-053, PB-054, PB-055, PB-056, PB-058
Interfacce: IF-14, IF-15
Come: prova del servizio con `python3 -I script/prova-vitraccia.py --base-url <URL> --credentials <file-locale>`; sul telefono impostare URL e credenziali, cercare artista/album/brano, scorrere oltre la prima pagina, aprire un album, avviare il brano, mettere in pausa durante il caricamento, saltare e riordinare la coda, osservare il precaricamento e provare il successivo senza rete quando già interamente in cache, riavviare l'app, svuotare la cache e disconnettersi. Verificare anche la coda e i comandi di riproduzione di Android Auto.
Dove: `script/prova-vitraccia.py`, nessun test selezionato per la parte sul telefono: prova manuale del PO
Criterio: letture autenticate, rinnovo e ricerca riusciti; il servizio restituisce audio e immagini effettivi, i byte di Range corrispondono alle posizioni richieste; UI reattiva durante buffering, comando Pausa rispettato, successivo coerente con la coda, nessun accesso alla cache dell'account precedente. I 502 remoti si registrano come impedimento esterno, non come prova di ascolto superata.
Ultimo esito: RAP-20261213-1

### VER-010 · Prova sul telefono

Scopo: validazione
Fase: collaudo
Metodo: dimostrazione; manuale
Requisiti: PB-001, PB-002, PB-003, PB-004, PB-012, PB-013, PB-014, PB-015, PB-016, PB-017, PB-048, PB-049, PB-057
Come: il PO installa la variante `prova` su un telefono con Android 16 (`docs/deploy.md`) e scorre l'elenco di controllo: libreria, code (trascinare e scorrere per togliere), playlist, editor dei tag, widget, temi e colori scelti, impostazioni, esportazione e importazione, scorciatoie, suonerie, introduzione, pannello del lettore (aprire, chiudere, coda), scorrimento rapido con la lettera, tutto schermo in verticale e in orizzontale con le due navigazioni, Indietro, permessi negati e concessi, convivenza con Vinyl
Dove: nessun test selezionato: prova manuale del PO
Criterio: nessuna regressione rispetto a Vinyl DEBUG
Ultimo esito: RAP-20261213-1

### VER-011 · Prova in auto

Scopo: validazione
Fase: collaudo
Metodo: dimostrazione; manuale
Requisiti: PB-007, PB-008, PB-012, PB-017, PB-020, PB-021, PB-023, PB-051, PB-058
Interfacce: IF-01
Come: il PO prova in Android Auto la libreria con l'app chiusa, la fine dei brani FLAC e MP3, lo shuffle per artista e l'avvio da Android Auto; log con `adb logcat -v threadtime`, tag `VinylPlayback`
Dove: nessun test selezionato: prova manuale del PO
Criterio: nessun silenzio oltre circa 1 s fra i brani, libreria subito navigabile
Ultimo esito: RAP-20261213-1

### VER-012 · Prova della migrazione

Scopo: validazione
Fase: collaudo
Metodo: dimostrazione; manuale
Requisiti: PB-040
Come: il PO confronta le playlist prima e dopo la migrazione
Dove: nessun test selezionato: prova manuale del PO
Criterio: stesso numero di brani e stesso ordine per ogni playlist
Ultimo esito: RAP-20261213-1

### VER-014 · Prova dei servizi online

Scopo: validazione
Fase: collaudo
Metodo: dimostrazione; manuale
Requisiti: PB-030, PB-041, PB-042, PB-043, PB-044, PB-045
Come: il PO apre schede di artisti e album noti e meno noti, un album senza copertina, un brano senza testo, «Informazioni sul brano»; poi spegne gli interruttori uno alla volta e controlla nel log `MusicInfo` che il servizio spento non riceva richieste
Dove: nessun test selezionato: prova manuale del PO
Criterio: i dati compaiono con la loro fonte; con un interruttore spento nessuna richiesta a quel servizio
Ultimo esito: RAP-20261213-1

### VER-015 · Prova della normalizzazione

Scopo: validazione
Fase: collaudo
Metodo: dimostrazione; manuale
Requisiti: PB-046
Come: il PO risincronizza la libreria con l'interruttore acceso e poi spento e confronta gli elenchi di artisti e album
Dove: nessun test selezionato: prova manuale del PO
Criterio: grafie dello stesso artista riunite, nessun album diviso o unito per errore, valori del file di nuovo visibili con l'interruttore spento
Ultimo esito: RAP-20261213-1

## Rilascio

### VER-013 · Pubblicazione nel test interno

Scopo: validazione
Fase: rilascio
Metodo: dimostrazione; esterna
Requisiti: PB-006, PB-007, PB-010, PB-016
Come: caricamento del bundle `play` nella traccia di test interno, installazione da Play, aggiornamento con una seconda release, Android Auto con «Origini sconosciute» disattivata
Dove: nessun test selezionato: prova esterna su Google Play
Criterio: caricamento accettato senza avvisi sui permessi, installazione e aggiornamento riusciti, TrackTwo visibile in auto
Ultimo esito: RAP-20261213-1
