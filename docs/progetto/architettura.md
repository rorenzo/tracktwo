# Architettura di TrackTwo

Documento di architettura (processo comune §5.2). Allineato al codice il 13/12/2026. Il codice Java sta sotto `app/src/main/java/com/poupa/vinylmusicplayer/` (namespace invariato, DEC-007).

Ultimo assegnato: IF-15

## Contesto

TrackTwo è un'app Android (minimo Android 8, destinazione Android 16) che riproduce la musica salvata sul telefono, anche da Android Auto. Non ha server propri: legge la libreria dal sistema (MediaStore) e dai file, e per biografie, immagini, copertine mancanti, testi e informazioni sui brani interroga servizi web aperti, senza chiavi, inviando solo nomi di artisti, album e brani e la durata. Ogni servizio si spegne con il suo interruttore (PB-041).

Dal 12/12/2026 il PO richiede anche il collegamento facoltativo a un account Vi-Traccia: libreria remota, ricerca e streaming con cache del successivo (PB-052…PB-054). Dal 13/12 il medesimo collegamento supporta anche Subsonic, navigazione gerarchica e Android Auto/voce (PB-055…PB-058, DEC-022/023). Questo collegamento ha credenziali proprie, configurate dall'utente, e usa la rete disponibile anche per il precaricamento; le restrizioni Wi-Fi dei metadati aperti restano di CSCI-INFO.

```
                 ┌──────────────── telefono ────────────────┐
 utente ──UI──▶  │ CSCI-UI ──▶ CSCI-SERVIZIO ◀── IF-01 ── Android Auto, altre app
                 │   │   ╲          │   └── IF-10 ──▶ altre app (avvisi)
                 │   ▼    ╲         ▼
                 │ CSCI-LIBRERIA ◀── IF-11 ── MediaStore, file, SAF
                 │   │            CSCI-IMMAGINI
                 │   ▼               │
                 │ CSCI-INFO ◀───────┘
                 └───┼──────────────────────────────────────┘
                     └── IF-02…IF-09 ──▶ MusicBrainz, ListenBrainz, Wikidata, Wikipedia,
                                          Cover Art Archive, LRCLIB, Wikimedia Commons
```

## Componenti

### CSCI-UI · Interfaccia utente

Responsabilità: schermate, elenchi, dialoghi, impostazioni, temi e colori scelti dall'utente (pacchetto `theme`, al posto di app-theme-helper), pannello del lettore e della coda (SPEC-UI-02), widget, scorciatoie, permessi, introduzione.
Dati: preferenze dell'utente (SharedPreferences), risorse e testi in tutte le lingue.
Percorsi: `app/src/main/java/com/poupa/vinylmusicplayer/ui/`, `app/src/main/java/com/poupa/vinylmusicplayer/theme/`, `app/src/main/java/com/poupa/vinylmusicplayer/adapter/`, `app/src/main/java/com/poupa/vinylmusicplayer/dialogs/`, `app/src/main/java/com/poupa/vinylmusicplayer/preferences/`, `app/src/main/java/com/poupa/vinylmusicplayer/views/`, `app/src/main/java/com/poupa/vinylmusicplayer/appshortcuts/`, `app/src/main/java/com/poupa/vinylmusicplayer/appwidgets/`, `app/src/main/java/com/poupa/vinylmusicplayer/misc/`, `app/src/main/java/com/poupa/vinylmusicplayer/interfaces/`, `app/src/main/res/`, `app/src/main/assets/`, `app/src/main/AndroidManifest.xml`
Requisiti: PB-002, PB-003, PB-004, PB-005, PB-014, PB-015, PB-016, PB-017, PB-041, PB-044, PB-048, PB-049, PB-055, PB-056, PB-057

### CSCI-SERVIZIO · Riproduzione

Responsabilità: servizio in primo piano, lettore, coda, focus audio, notifica, sessione multimediale, albero di navigazione per Android Auto, avvisi alle altre app, rilevamento della fine dei brani.
Dati: coda e posizione salvate (SQLite), conteggi di riproduzione.
Percorsi: `app/src/main/java/com/poupa/vinylmusicplayer/service/`, `app/src/main/java/com/poupa/vinylmusicplayer/helper/MusicPlayerRemote.java`
Requisiti: PB-007, PB-012, PB-013, PB-020, PB-021, PB-023, PB-051, PB-058

### CSCI-LIBRERIA · Libreria musicale

Responsabilità: scansione e sincronizzazione con MediaStore, lettura e scrittura dei tag con TagLib su descrittori di file (al posto di jaudiotagger, PB-048), normalizzazione dei nomi all'importazione, database della libreria, playlist, cronologia, esclusioni, ordinamenti, testi presenti nei file.
Dati: database della libreria (SQLite), playlist (SharedPreferences), cronologia, conteggi ed esclusioni (SQLite).
Percorsi: `app/src/main/java/com/poupa/vinylmusicplayer/discog/`, `app/src/main/java/com/poupa/vinylmusicplayer/loader/`, `app/src/main/java/com/poupa/vinylmusicplayer/provider/`, `app/src/main/java/com/poupa/vinylmusicplayer/model/`, `app/src/main/java/com/poupa/vinylmusicplayer/sort/`
Requisiti: PB-020, PB-022, PB-040, PB-046

### CSCI-INFO · Informazioni online

Responsabilità: identificazione di artisti, album e brani su MusicBrainz; biografie e descrizioni da Wikipedia; immagini degli artisti; ricerca delle copertine mancanti; testi da LRCLIB; informazioni sui brani; cache delle risposte, limiti di frequenza, interruttori dei servizi.
Dati: cache HTTP delle risposte (30 giorni), nessun dato dell'utente.
Percorsi: `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/`, `app/src/main/java/com/poupa/vinylmusicplayer/glide/artistimage/`
Requisiti: PB-030, PB-041, PB-042, PB-043, PB-044, PB-045

### CSCI-IMMAGINI · Immagini e copertine

Responsabilità: caricamento delle copertine dai tag, da MediaStore, dalla cartella dell'album e (tramite CSCI-INFO) dal Cover Art Archive; colori estratti dalle copertine; cache delle immagini.
Dati: cache di Glide.
Percorsi: `app/src/main/java/com/poupa/vinylmusicplayer/glide/`
Requisiti: PB-043, PB-049

### CSCI-COMUNE · Utilità comuni

Responsabilità: preferenze, accesso ai file e al Storage Access Framework, utilità di musica, colori, rete e registro degli errori usate da più componenti.
Percorsi: `app/src/main/java/com/poupa/vinylmusicplayer/util/`, `app/src/main/java/com/poupa/vinylmusicplayer/helper/`, `app/src/main/java/com/poupa/vinylmusicplayer/App.java`
Requisiti: PB-016, PB-041, PB-049

### CSCI-STRUMENTI · Build, verifiche e strumenti

Responsabilità: configurazione di build e versioni delle dipendenze, varianti `play` e `dev`, flusso CI, generazione di icone, crediti e licenze, controllo dei collegamenti e verifiche del repository.
Percorsi: `build.gradle`, `app/build.gradle`, `settings.gradle`, `gradle.properties`, `gradle/libs.versions.toml`, `script/`, `.github/workflows/ci.yml`
Requisiti: PB-001, PB-006, PB-008, PB-010, PB-011, PB-047, PB-048, PB-050

### CSCI-VITRACCIA · Servizi streaming Vi-Traccia e Subsonic

Responsabilità: configurazione dell'account e archivio cifrato senza backup, riconoscimento del fornitore e client StreamingClient (Vi-Traccia/Subsonic), sessione HTTP, catalogo paginato e ricerca con cronologia della navigazione, riferimenti dei brani remoti nella coda, letture audio e cache predittiva limitata, copertine e separazione dagli strumenti che scrivono file locali.
Dati: configurazione cifrata in noBackupFilesDir, token solo in memoria, cache privata da 256 MiB, riferimenti e metadati senza credenziali nella coda SQLite.
Percorsi: `app/src/main/java/com/poupa/vinylmusicplayer/vitraccia/`, `app/src/main/java/com/poupa/vinylmusicplayer/ui/activities/VitracciaActivity.java`, `app/src/main/java/com/poupa/vinylmusicplayer/ui/activities/OnlineLibraryActivity.java`, `app/src/main/java/com/poupa/vinylmusicplayer/ui/activities/VitracciaSettingsActivity.java`, `app/src/main/java/com/poupa/vinylmusicplayer/service/MultiPlayer.java`, `app/src/main/java/com/poupa/vinylmusicplayer/service/MusicService.java`, `app/src/main/java/com/poupa/vinylmusicplayer/provider/MusicPlaybackQueueStore.java`
Requisiti: PB-052, PB-053, PB-054, PB-055, PB-056, PB-058

## Interfacce

### IF-01 · Navigazione e comandi per Android Auto e altre app

Tra: CSCI-SERVIZIO → esterno
Tipo: API non HTTP
Dati: albero dei contenuti (`MediaBrowserServiceCompat`), comandi e stato della sessione (`MediaSessionCompat`)
Modo: asincrona
Contratto: navigazione-android-auto; versione: 1.1.0; dettaglio: docs/progetto/interfacce/android-auto.md
Requisiti: PB-007, PB-020, PB-023, PB-058

### IF-02 · MusicBrainz

Tra: CSCI-INFO → esterno
Tipo: API HTTP
Dati: ricerca di artisti, gruppi di pubblicazioni e registrazioni per nome; dettagli con relazioni
Modo: sincrona
Contratto: musicbrainz; versione: 2.0.0-tracktwo.1; openapi: docs/progetto/interfacce/musicbrainz.openapi.yaml; fonte: MusicBrainz API v2, documentazione https://musicbrainz.org/doc/MusicBrainz_API, nessun contratto pubblicato dal fornitore
Requisiti: PB-030, PB-043, PB-044, PB-045

### IF-03 · ListenBrainz

Tra: CSCI-INFO → esterno
Tipo: API HTTP
Dati: metadati di un artista, fra cui la sua voce di Wikidata
Modo: sincrona
Contratto: listenbrainz; versione: 1.0.0-tracktwo.1; openapi: docs/progetto/interfacce/listenbrainz.openapi.yaml; fonte: ListenBrainz API 1, documentazione https://listenbrainz.readthedocs.io
Requisiti: PB-030, PB-045

### IF-04 · Wikidata

Tra: CSCI-INFO → esterno
Tipo: API HTTP
Dati: collegamenti alle voci di Wikipedia e proprietà «immagine» (P18) di una voce
Modo: sincrona
Contratto: wikidata; versione: 1.0.0-tracktwo.1; openapi: docs/progetto/interfacce/wikidata.openapi.yaml; fonte: MediaWiki Action API di Wikidata, documentazione https://www.wikidata.org/w/api.php
Requisiti: PB-030, PB-045

### IF-05 · Wikipedia

Tra: CSCI-INFO → esterno
Tipo: API HTTP
Dati: riassunto di una voce
Modo: sincrona
Contratto: wikipedia; versione: 1.0.0-tracktwo.1; openapi: docs/progetto/interfacce/wikipedia.openapi.yaml; fonte: Wikimedia REST API, `page/summary`, documentazione https://en.wikipedia.org/api/rest_v1/
Requisiti: PB-030

### IF-06 · Cover Art Archive

Tra: CSCI-INFO → esterno
Tipo: API HTTP
Dati: immagine del fronte di un gruppo di pubblicazioni
Modo: sincrona
Contratto: coverartarchive; versione: 1.0.0-tracktwo.1; openapi: docs/progetto/interfacce/coverartarchive.openapi.yaml; fonte: Cover Art Archive API, documentazione https://musicbrainz.org/doc/Cover_Art_Archive/API
Requisiti: PB-030, PB-043

### IF-07 · Deezer

Tra: CSCI-INFO → esterno
Tipo: API HTTP
Dati: ricerca di un artista per nome, URL della sua immagine
Modo: asincrona
Contratto: deezer; versione: 1.0.0-tracktwo.1; openapi: docs/progetto/interfacce/deezer.openapi.yaml; fonte: API pubblica di Deezer, `search/artist`
Requisiti: PB-045
Stato: ritirata
Motivo: le immagini degli artisti vengono da Wikimedia Commons (PB-045, DEC-014); il codice di Deezer è tolto
Commit di archiviazione: 8f513ab0 (ultimo commit con l'interfaccia attiva)
Successore: IF-09

### IF-08 · LRCLIB

Tra: CSCI-INFO → esterno
Tipo: API HTTP
Dati: testo semplice e sincronizzato di un brano, cercato per titolo, artista, album e durata
Modo: sincrona
Contratto: lrclib; versione: 1.0.0-tracktwo.1; openapi: docs/progetto/interfacce/lrclib.openapi.yaml; fonte: LRCLIB API, documentazione https://lrclib.net/docs
Requisiti: PB-042

### IF-09 · Wikimedia Commons

Tra: CSCI-INFO → esterno
Tipo: API HTTP
Dati: URL in miniatura, autore e licenza di un file
Modo: sincrona
Contratto: commons; versione: 1.0.0-tracktwo.1; openapi: docs/progetto/interfacce/commons.openapi.yaml; fonte: MediaWiki Action API di Wikimedia Commons, `prop=imageinfo`, documentazione https://commons.wikimedia.org/w/api.php
Requisiti: PB-045

### IF-10 · Avvisi di riproduzione alle altre app

Tra: CSCI-SERVIZIO → esterno
Tipo: API non HTTP
Dati: brano corrente, stato di riproduzione, coda cambiata (broadcast)
Modo: asincrona
Contratto: avvisi-riproduzione; versione: 1.0.0; dettaglio: docs/progetto/interfacce/avvisi-riproduzione.md
Requisiti: PB-001, PB-013

### IF-11 · Archiviazione di Android

Tra: CSCI-LIBRERIA → esterno
Tipo: API non HTTP
Dati: brani e album di MediaStore, file audio e immagini della cartella, accesso concesso alle cartelle (Storage Access Framework)
Modo: sincrona
Contratto: archiviazione-android; versione: 1.0.0; dettaglio: docs/progetto/interfacce/archiviazione-android.md
Requisiti: PB-016, PB-020, PB-046, PB-049

### IF-12 · Interfaccia utente

Tra: CSCI-UI → esterno
Tipo: interfaccia utente
Dati: schermate, notifica, widget, scorciatoie, Android Auto
Modo: non applicabile
Contratto: nessuno: le schermate sono descritte dai requisiti
Requisiti: PB-002, PB-014, PB-015, PB-016, PB-017, PB-041

### IF-13 · File scambiati con l'utente

Tra: CSCI-LIBRERIA → esterno
Tipo: file
Dati: playlist M3U esportate, impostazioni esportate e importate, testi `.lrc`/`.txt` accanto ai brani, tag dei file scritti dall'editor
Modo: non applicabile
Contratto: nessuno: formati M3U e LRC di uso comune, impostazioni in JSON dell'app
Requisiti: PB-040, PB-042

### IF-14 · API della libreria Vi-Traccia

Tra: CSCI-VITRACCIA → esterno
Tipo: API HTTP
Dati: autenticazione e rinnovo, catalogo musicale, ricerca, audio e copertine; il client usa la superficie music, non il laboratorio o il gateway Subsonic
Modo: sincrona
Contratto: vitraccia; versione: 0.1.0; riservato: docs/openapi.json; fonte: contratto locale del fornitore e documentazione dell'istanza fornita dal PO, originale escluso da Git su richiesta esplicita
Requisiti: PB-052, PB-053, PB-054, PB-055, PB-056, PB-058

### IF-15 · Subsonic REST per catalogo e media

Tra: CSCI-VITRACCIA → esterno
Tipo: API HTTP
Dati: ping autenticato, artisti e album ID3, ricerca, brano, audio originale e copertine; parametri u/t/s oppure u/p per server che rifiutano i token
Modo: sincrona
Contratto: subsonic; versione: 1.0.0; openapi: docs/progetto/interfacce/subsonic.openapi.yaml; fonte: https://www.subsonic.org/pages/api.jsp e https://opensubsonic.github.io/docs/
Requisiti: PB-055, PB-056, PB-058

## Flussi principali

- **Avvio della riproduzione**: l'utente, la notifica, un pulsante multimediale o Android Auto (IF-01) inviano un comando al servizio, che porta il lettore in primo piano, chiede il focus audio e avvia il brano; la fine del brano arriva dal lettore o dal rilevamento di riserva (PB-021).
- **Importazione della libreria**: CSCI-LIBRERIA legge da MediaStore (IF-11) i brani nuovi o cambiati, ne legge i tag, li normalizza (PB-046, SPEC-LIB-01) e li registra nel database; le schermate e l'albero di Android Auto leggono il database.
- **Informazioni online**: una schermata o un caricatore di immagini chiede a CSCI-INFO un dato; CSCI-INFO controlla interruttore e rete, identifica l'oggetto su MusicBrainz e interroga il servizio del dato (IF-02…IF-09), con cache e limiti (SPEC-INFO-01).

## Distribuzione

Un solo processo Android: attività dell'interfaccia e servizio di riproduzione. Due varianti di build (`play`, `dev`), descritte in `docs/deploy.md`.

## Vincoli e qualità

- Nessuna chiave né credenziale incorporata nel repository o nelle build (PROC-10, PB-030, VER-003); le credenziali Vi-Traccia inserite dall'utente sono cifrate sul dispositivo (PB-052).
- Rispetto delle regole dei servizi aperti: identificazione dell'app, una richiesta al secondo a MusicBrainz, cache (SPEC-INFO-01).
- I metadati aperti inviano solo nomi e durata dei brani e sono spegnibili (PB-041); dati del collegamento Vi-Traccia in PB-052 e nell'informativa PRIVACY.md.

## Matrice di progetto

| Componente | Funzione | Progetto dedicato |
|---|---|---|
| CSCI-INFO, CSCI-IMMAGINI | servizi online (identificazione, biografie, immagini degli artisti, copertine mancanti, testi, informazioni sul brano, interruttori) | [SPEC-INFO-01](specifiche/servizi-online.md) |
| CSCI-VITRACCIA | tutto il componente | [SPEC-VIT-01](specifiche/vitraccia.md) |
| CSCI-LIBRERIA | normalizzazione all'importazione | [SPEC-LIB-01](specifiche/libreria.md) |
| CSCI-LIBRERIA | resto del componente (scansione, database, playlist, cronologia, esclusioni) | nessuno: comportamento di Vinyl invariato, descritto dai requisiti |
| CSCI-SERVIZIO | avvio e fine dei brani | da scrivere |
| CSCI-SERVIZIO | resto del componente (coda, notifica, sessione, albero di Android Auto, avvisi) | nessuno: contratti in IF-01 e IF-10 |
| CSCI-UI | Informazioni, crediti e sostegno | [SPEC-UI-03](specifiche/interfaccia.md) |
| CSCI-UI | tutto schermo | da scrivere |
| CSCI-UI | pannello del lettore e della coda | [SPEC-UI-02](specifiche/interfaccia.md) |
| CSCI-UI | resto del componente (schermate, impostazioni, permessi, temi, widget) | nessuno: requisiti PB-014…PB-017 e PB-041 bastano |
| CSCI-IMMAGINI | resto del componente (copertine locali, colori, cache) | nessuno: comportamento di Vinyl invariato |
| CSCI-COMUNE | tutto il componente | nessuno: utilità senza decisioni proprie |
| CSCI-STRUMENTI | controllo dei collegamenti | nessuno: il processo comune §6.2 e l'Appendice A ne sono la specifica |
| CSCI-STRUMENTI | resto del componente (build, varianti, CI, icone, crediti, licenze, verifiche del repository) | nessuno: descritti da README e `docs/deploy.md` |
