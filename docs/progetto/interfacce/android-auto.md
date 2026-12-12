# Specifica dell'interfaccia IF-01 · Navigazione e comandi per Android Auto e altre app

Versione: 1.0.0
Baseline: ae0e930e
Stato: recuperata il 12/12/2026

Operazioni o messaggi: offerte da `MusicService` (`MediaBrowserServiceCompat`) e da `MediaSessionCallback` (`MediaSessionCompat.Callback`). `onGetRoot`: restituisce la radice `__ROOT__` ai chiamanti ammessi da `app/src/main/res/xml/allowed_media_browser_callers.xml` e dal controllo delle firme in `app/src/main/java/com/poupa/vinylmusicplayer/util/PackageValidator.kt`; ai suggerimenti `EXTRA_RECENT` risponde con la sola coda recente. `onLoadChildren`: figli di un nodo, costruiti da `BrowsableMusicProvider`. Comandi della sessione: riproduci, pausa, riproduci/pausa, successivo, precedente, stop, vai a una posizione (`ACTION_PLAY`, `ACTION_PAUSE`, `ACTION_PLAY_PAUSE`, `ACTION_SKIP_TO_NEXT`, `ACTION_SKIP_TO_PREVIOUS`, `ACTION_STOP`, `ACTION_SEEK_TO`), `onPlayFromMediaId`, `onPlayFromSearch`, `onCustomAction` (ripetizione, casuale, preferito). Errori: un identificativo sconosciuto dà un elenco vuoto, mai un'eccezione verso il chiamante.
Dati: identificativi dei nodi formati da categorie separate da `__/__` e da una foglia separata da `__|__` (`BrowsableMediaIDHelper`): radice `__ROOT__`; categorie `__BY_LAST_ADDED__`, `__BY_HISTORY__`, `__BY_NOT_RECENTLY_PLAYED__`, `__BY_TOP_TRACKS__`, `__BY_PLAYLIST__`, `__BY_ALBUM__`, `__BY_ARTIST__`, `__BY_SHUFFLE__`, `__BY_QUEUE__`; voce `__ARTIST_SHUFFLE__` in testa alla pagina di un artista (PB-023). Ogni elemento è un `MediaBrowserCompat.MediaItem` con titolo, sottotitolo e copertina; la sessione pubblica metadati (`MediaMetadataCompat`) e stato (`PlaybackStateCompat`) del brano corrente.
Trasporto: Binder di Android, servizio esportato con l'azione `android.media.browse.MediaBrowserService` dichiarato in `app/src/main/AndroidManifest.xml`.
Sequenze e stati: il client si collega, chiede la radice, scorre i nodi e invia comandi; se l'app non è aperta il servizio carica la libreria dal database e la sincronizza prima di rispondere (PB-020); un comando di riproduzione porta il servizio in primo piano (PB-012).
Concorrenza, tempi e limiti: le risposte di `onLoadChildren` si inviano dopo il caricamento della libreria (`result.detach()`); nessun limite al numero di elementi oltre a quelli imposti da Android Auto.
Sicurezza: solo i chiamanti ammessi dall'elenco e dalle firme ricevono la radice; gli altri ricevono `null`.
Versioni e compatibilità: cambiare la forma degli identificativi dei nodi o togliere un comando aumenta la versione maggiore; le categorie nuove la minore.
Verifica: VER-008
