# Verifica e validazione di TrackTwo

Procedure di verifica e di validazione (processo comune §5.4). VER-001…VER-013 vengono dal piano v0.2 del 09/12/2026, quando il prodotto si chiamava ancora pianoB ([archivio](../archivio/piano-pianob.md)), con gli stessi identificativi.

Ultimo assegnato: VER-015

Ambiente di sviluppo: Linux con JDK 17 o successivo, SDK Android con la piattaforma 37, Python 3; nessun emulatore (manca l'accelerazione hardware), quindi le prove dell'interfaccia sono del PO sul telefono (collaudo).

## Fase di sviluppo

### VER-001 · Build, test di unità e lint

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-001, PB-006, PB-008, PB-010, PB-011, PB-012, PB-013, PB-016, PB-017, PB-020, PB-021, PB-022, PB-023, PB-030, PB-041, PB-042, PB-043, PB-044, PB-045, PB-046, PB-047, PB-048, PB-049, PB-051
Come: `./gradlew testProvaDebugUnitTest lintProvaDebug assembleProvaDebug assembleProvaRelease bundlePlayRelease`; con AGP 9 i test di unità si creano solo per il tipo di build dei test (debug)
Dove: tutti i test sotto `app/src/test/java/`
Criterio: build riuscite, nessun test fallito o saltato senza motivo, nessun rilievo di lint nuovo rispetto a `app/lint-baseline.xml` con gravità errore
Ultimo esito: non eseguita

### VER-002 · Ispezione di nome, logo, avvisi, rimandi e documenti pubblici

Scopo: verifica
Fase: sviluppo
Metodo: ispezione; manuale
Requisiti: PB-002, PB-003, PB-004, PB-005, PB-050
Come: `python3 -I script/verifica-repository.py nomi` (cerca «Vinyl» e gli URL di Vinyl nelle risorse e nel codice fuori dai crediti, dalle licenze e dalla storia delle versioni); poi lettura di README, `LICENSE.txt`, `PRIVACY.md`, schermata Informazioni e icone in `docs/grafica/`
Dove: `script/verifica-repository.py`
Criterio: lo script non trova occorrenze fuori dalle eccezioni; l'ispezione trova gli avvisi di PB-004 e i contenuti di PB-050
Ultimo esito: non eseguita

### VER-003 · Nessuna chiave né file riservato nel repository

Scopo: verifica
Fase: sviluppo
Metodo: analisi; automatica
Requisiti: PB-030, PB-045, PB-050
Come: `python3 -I script/verifica-repository.py segreti`
Dove: `script/verifica-repository.py`
Criterio: nessun file di chiavi (`.jks`, `.keystore`, `upload-keystore.properties`), nessuna chiave API riconoscibile e nessun file escluso da `.gitignore` nell'indice di Git
Ultimo esito: non eseguita

### VER-004 · Controllo dei collegamenti del processo

Scopo: verifica
Fase: sviluppo
Metodo: analisi; automatica
Requisiti: nessuno: scopo tecnico, controllo dei collegamenti del processo comune (§6.2), con i propri test
Come: `python3 -I script/tracciabilita.py --check` e `python3 -I -m unittest discover -s script/tests`
Dove: `script/tracciabilita.py`, `script/tests/test_tracciabilita.py`
Criterio: nessun errore e nessuna lacuna non dichiarata o non più esistente; test del controllo superati
Ultimo esito: non eseguita

### VER-005 · Contratti delle API HTTP usate

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-030, PB-042, PB-043, PB-044, PB-045
Interfacce: IF-02, IF-03, IF-04, IF-05, IF-06, IF-08, IF-09
Come: `./gradlew testProvaDebugUnitTest --tests '*ApiContractTest'`
Dove: `app/src/test/java/com/poupa/vinylmusicplayer/musicinfo/ApiContractTest.java`
Criterio: ogni file OpenAPI è valido nel suo formato (versione 3.x, `info.version`, percorsi e parametri); ogni operazione delle interfacce Retrofit ha nel contratto lo stesso metodo, percorso e parametri di interrogazione; ogni URL costruito dal codice corrisponde a un'operazione del contratto; i contratti sono ingressi dichiarati del task di test, quindi una loro modifica rifà la verifica (provato alterando un parametro di LRCLIB: il test fallisce)
Ultimo esito: non eseguita

### VER-006 · Test di unità dei servizi online

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-030, PB-041, PB-042, PB-043, PB-044, PB-045
Come: `./gradlew testProvaDebugUnitTest --tests 'com.poupa.vinylmusicplayer.musicinfo.*'`
Dove: `app/src/test/java/com/poupa/vinylmusicplayer/musicinfo/`
Criterio: tutti i test superati; coprono le scelte di SPEC-INFO-01 (identificazione, durata, lingua, testi sincronizzati e strumentali, credito delle immagini, interruttori e rete)
Ultimo esito: non eseguita

### VER-007 · Test di unità della normalizzazione

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-046
Come: `./gradlew testProvaDebugUnitTest --tests 'com.poupa.vinylmusicplayer.discog.tagging.*'`
Dove: `app/src/test/java/com/poupa/vinylmusicplayer/discog/tagging/NameNormalizerTest.java`
Criterio: tutti i test superati; coprono le regole di SPEC-LIB-01, i casi da non toccare («Aftermath», «Simon & Garfunkel») e il tempo per 10.000 brani sotto il secondo sulla macchina di build
Ultimo esito: non eseguita

### VER-008 · Albero di navigazione per Android Auto

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-020, PB-023
Interfacce: IF-01, IF-10, IF-11
Come: `./gradlew testProvaDebugUnitTest --tests '*BrowsableMediaIDHelperTest' --tests '*DiscographyOrphanCleanupTest'`, poi lettura delle specifiche di interfaccia contro i nomi delle azioni e degli identificativi nel codice
Dove: `app/src/test/java/com/poupa/vinylmusicplayer/service/BrowsableMediaIDHelperTest.java`, `app/src/test/java/com/poupa/vinylmusicplayer/discog/DiscographyOrphanCleanupTest.java`
Criterio: test superati; identificativi dei nodi, azioni e chiavi degli avvisi nel codice uguali a quelli delle specifiche di interfaccia
Ultimo esito: non eseguita

### VER-009 · Dipendenze aggiornate e mantenute

Scopo: verifica
Fase: sviluppo
Metodo: analisi; automatica
Requisiti: PB-047, PB-048
Come: `python3 -I script/verifica-repository.py dipendenze` (senza rete: nessuna libreria abbandonata dell'elenco di PB-048, nessun repository JitPack, Jetifier spento); `python3 -I script/verifica-repository.py dipendenze --rete` (confronto delle versioni del catalogo e del wrapper di Gradle con l'ultima stabile pubblicata)
Dove: `script/verifica-repository.py`
Criterio: nessuna libreria vietata, nessun JitPack, Jetifier spento; con la rete, nessuna versione stabile più recente senza motivo scritto nel catalogo
Ultimo esito: non eseguita

## Collaudo

### VER-010 · Prova sul telefono

Scopo: validazione
Fase: collaudo
Metodo: dimostrazione; manuale
Requisiti: PB-001, PB-002, PB-003, PB-004, PB-012, PB-013, PB-014, PB-015, PB-016, PB-017, PB-048, PB-049
Come: il PO installa la variante `prova` sul Pixel con Android 16 (`docs/deploy.md`) e scorre l'elenco di controllo: libreria, code (trascinare e scorrere per togliere), playlist, editor dei tag, widget, temi e colori scelti, impostazioni, esportazione e importazione, scorciatoie, suonerie, introduzione, pannello del lettore (aprire, chiudere, coda), scorrimento rapido con la lettera, tutto schermo in verticale e in orizzontale con le due navigazioni, Indietro, permessi negati e concessi, convivenza con Vinyl
Dove: nessun test selezionato: prova manuale del PO
Criterio: nessuna regressione rispetto a Vinyl DEBUG
Ultimo esito: non eseguita

### VER-011 · Prova in auto

Scopo: validazione
Fase: collaudo
Metodo: dimostrazione; manuale
Requisiti: PB-007, PB-008, PB-012, PB-017, PB-020, PB-021, PB-023, PB-051
Come: il PO prova in Android Auto la libreria con l'app chiusa, la fine dei brani FLAC e MP3, lo shuffle per artista e l'avvio da Android Auto; log con `adb logcat -v threadtime`, tag `VinylPlayback`
Dove: nessun test selezionato: prova manuale del PO
Criterio: nessun silenzio oltre circa 1 s fra i brani, libreria subito navigabile
Ultimo esito: non eseguita

### VER-012 · Prova della migrazione

Scopo: validazione
Fase: collaudo
Metodo: dimostrazione; manuale
Requisiti: PB-040
Come: il PO confronta le playlist prima e dopo la migrazione
Dove: nessun test selezionato: prova manuale del PO
Criterio: stesso numero di brani e stesso ordine per ogni playlist
Ultimo esito: non eseguita

### VER-014 · Prova dei servizi online

Scopo: validazione
Fase: collaudo
Metodo: dimostrazione; manuale
Requisiti: PB-030, PB-041, PB-042, PB-043, PB-044, PB-045
Come: il PO apre schede di artisti e album noti e meno noti, un album senza copertina, un brano senza testo, «Informazioni sul brano»; poi spegne gli interruttori uno alla volta e controlla nel log `MusicInfo` che il servizio spento non riceva richieste
Dove: nessun test selezionato: prova manuale del PO
Criterio: i dati compaiono con la loro fonte; con un interruttore spento nessuna richiesta a quel servizio
Ultimo esito: non eseguita

### VER-015 · Prova della normalizzazione

Scopo: validazione
Fase: collaudo
Metodo: dimostrazione; manuale
Requisiti: PB-046
Come: il PO risincronizza la libreria con l'interruttore acceso e poi spento e confronta gli elenchi di artisti e album
Dove: nessun test selezionato: prova manuale del PO
Criterio: grafie dello stesso artista riunite, nessun album diviso o unito per errore, valori del file di nuovo visibili con l'interruttore spento
Ultimo esito: non eseguita

## Rilascio

### VER-013 · Pubblicazione nel test interno

Scopo: validazione
Fase: rilascio
Metodo: dimostrazione; esterna
Requisiti: PB-006, PB-007, PB-010, PB-016
Come: caricamento del bundle `play` nella traccia di test interno, installazione da Play, aggiornamento con una seconda release, Android Auto con «Origini sconosciute» disattivata
Dove: nessun test selezionato: prova esterna su Google Play
Criterio: caricamento accettato senza avvisi sui permessi, installazione e aggiornamento riusciti, TrackTwo visibile in auto
Ultimo esito: non eseguita
