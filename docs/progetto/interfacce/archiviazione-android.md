# Specifica dell'interfaccia IF-11 · Archiviazione di Android

Versione: 1.0.0
Baseline: 20bdc58f
Stato: recuperata il 12/12/2026

Operazioni o messaggi: (1) MediaStore: interrogazione di `MediaStore.Audio.Media` per i brani (`MediaStoreBridge.getAllSongs`) e miniatura dell'album con `ContentResolver.loadThumbnail` sull'URI di `MediaStore.Audio.Albums`; osservazione dei cambi (`MediaStoreObserver`). (2) File: lettura dei tag con TagLib su un descrittore aperto dal percorso o, se il percorso non è leggibile, tramite MediaStore; scrittura dei tag dall'editor su un descrittore MediaStore aperto in lettura-scrittura (mai troncato); testi `.lrc`/`.txt` accanto al brano, immagini `cover`/`album`/`folder` nella cartella dell'album (PB-049). (3) Storage Access Framework: albero di cartelle concesso dall'utente (`ACTION_OPEN_DOCUMENT_TREE`, permesso persistente) per scrivere i tag e, da Android 13, per leggere le immagini nella cartella (PB-049); selettore di sistema per le immagini scelte dall'utente. Errori: permesso mancante, file assente o non leggibile danno un risultato vuoto e una riga di log; la sincronizzazione non parte senza il permesso sull'audio (PB-016).
Dati: colonne `_ID`, `TITLE`, `ARTIST`, `ALBUM`, `ALBUM_ID`, `ARTIST_ID`, `DATA`, `DURATION`, `TRACK`, `YEAR`, `DATE_ADDED`, `DATE_MODIFIED` e gli equivalenti dei tag letti dai file; identificativi dei documenti SAF nella forma `<volume>:<percorso relativo>`.
Trasporto: content provider di sistema e file system, nello stesso telefono.
Sequenze e stati: all'avvio e a ogni cambio segnalato la libreria si sincronizza (CSCI-LIBRERIA); il permesso sull'audio si chiede prima (PB-016); l'albero SAF si chiede una volta e resta concesso finché l'utente non lo revoca.
Concorrenza, tempi e limiti: la sincronizzazione gira su un thread di sfondo, una alla volta; letture dei file su thread di sfondo o di Glide.
Sicurezza: `READ_MEDIA_AUDIO` (fino ad Android 12 `READ_EXTERNAL_STORAGE`); nessun permesso sulle immagini (PB-016); scrittura solo nell'albero concesso dall'utente.
Versioni e compatibilità: rinvio: documentazione di Android per `MediaStore` e Storage Access Framework, livelli API 26–36; questa specifica cambia versione maggiore se TrackTwo chiede un permesso in più.
Verifica: VER-008
