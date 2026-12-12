# Specifiche dei servizi online

Area `INFO`. Ultimo assegnato: SPEC-INFO-01

### SPEC-INFO-01 · Informazioni online da servizi aperti

Requisiti: PB-030, PB-041, PB-042, PB-043, PB-044, PB-045
Baseline: ae0e930e (stato di partenza: biografie, descrizioni e copertina dell'editor dei tag già realizzate; il resto è previsto)
Stato: proposta

Scopo: dare biografie, descrizioni degli album, immagini degli artisti, copertine mancanti, testi e informazioni sui brani da servizi aperti e senza chiave, con un interruttore per servizio, senza bloccare l'interfaccia e rispettando le regole dei servizi.

Struttura:
- `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/MusicInfoRepository.java`: punto d'ingresso unico; client HTTP condiviso, cache, limiti di frequenza; metodi asincroni per le schermate (risultato sul thread principale) e metodi bloccanti per i caricatori di immagini di Glide, che girano già su thread propri;
- `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/MusicInfoServices.java`: interfacce Retrofit di MusicBrainz, ListenBrainz, Wikidata, Wikipedia, LRCLIB e Commons, una per servizio, con le sole operazioni dei contratti IF-02…IF-09;
- `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/MusicInfoLookup.java`: le scelte, in funzioni pure e provate da test di unità: quale risultato vale, quali URL, quale lingua, quale testo;
- `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/OnlineServices.java`: gli interruttori (PB-041) e il criterio di rete;
- `app/src/main/res/xml/pref_online_services.xml`: la pagina «Servizi online» delle impostazioni, con le chiavi degli interruttori;
- `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/model/` : i modelli JSON delle risposte (`MusicBrainzModels`, `ListenBrainzModels`, `WikiModels`, `LrclibModels`, `CommonsModels`);
- `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/ArtistImageInfo.java`: immagine di Commons con autore, licenza e pagina;
- `app/src/main/java/com/poupa/vinylmusicplayer/glide/artistimage/ArtistImageFetcher.java`: immagine dell'artista per Glide, con la ricerca sul thread delle immagini e risposta asincrona;
- `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/OnlineCovers.java`: file delle copertine scaricate e degli album senza copertina;
- `app/src/main/java/com/poupa/vinylmusicplayer/glide/audiocover/AbsCoverFetcher.java` e `app/src/main/java/com/poupa/vinylmusicplayer/glide/audiocover/SongCoverFetcher.java`: le fonti della copertina di un brano, il Cover Art Archive per ultimo;
- `app/src/main/java/com/poupa/vinylmusicplayer/service/MusicService.java`: la copertina della sessione multimediale, aggiornata quando arriva quella scaricata;
- `app/src/main/java/com/poupa/vinylmusicplayer/ui/fragments/player/AbsPlayerFragment.java`: testi del brano corrente, dal file o da LRCLIB;
- `app/src/main/java/com/poupa/vinylmusicplayer/dialogs/SongDetailDialog.java`: informazioni sul brano.

Interfacce:
- ingressi: nomi di artista, album e titolo come stanno nella libreria (già normalizzati, SPEC-LIB-01), durata del brano, lingua del telefono;
- uscite: testo Markdown con fonte e licenza (biografie, descrizioni), URL e credito di un'immagine, flusso di byte della copertina, testo LRC o semplice con la fonte, informazioni del brano; `null` quando non c'è un risultato affidabile, quando il servizio è spento o quando la rete non è ammessa;
- configurazione: interruttori `online_wikipedia`, `online_artist_images`, `online_covers`, `online_lyrics`, `online_track_info` (tutti accesi di predefinito, esportabili) e la scelta di rete esistente `auto_download_images_policy` (sempre, solo Wi-Fi, mai);
- precondizione: nessuna chiamata dal thread principale (i metodi bloccanti lo controllano).

Dipendenze: usa OkHttp, Retrofit e Gson; MusicBrainz (IF-02), ListenBrainz (IF-03), Wikidata (IF-04), Wikipedia (IF-05), Cover Art Archive (IF-06), LRCLIB (IF-08), Commons (IF-09). È usata da schede di artista e album, editor dei tag, lettore, dialogo delle informazioni sul brano, caricatori di Glide.

Comportamento:
- **Interruttori.** Due controlli. `OnlineServices.isAllowedOnDemand(servizio)` vale vero se l'interruttore del servizio è acceso e la rete non è esclusa («mai»): è il cancello di ogni metodo pubblico di `MusicInfoRepository` e dei caricatori di immagini, quindi con il servizio spento o con «mai» non parte nulla, nemmeno l'identificazione su MusicBrainz. `OnlineServices.isAllowed(context, servizio)` chiede in più che la scelta di rete sia soddisfatta in quel momento («solo Wi-Fi» con il Wi-Fi attivo): lo usano i caricamenti automatici (biografia all'apertura della scheda, immagini, copertine, testi, informazioni). Un'azione esplicita dell'utente (voce «Biografia» o «Wiki» del menu, editor dei tag) passa anche sui dati mobili, come in Vinyl. L'identificazione su MusicBrainz non ha un interruttore proprio: serve ai servizi che la usano e parte solo per loro.
- **Identificazione.** Artista: ricerca per nome; vale il primo risultato con lo stesso nome normalizzato e punteggio da 80, altrimenti il primo con punteggio da 95. Album: ricerca del gruppo di pubblicazioni per titolo e artista, stesso criterio. Brano: ricerca della registrazione per titolo e artista; vale con lo stesso titolo e lo stesso artista normalizzati e, se la durata è nota da entrambe le parti, con una differenza entro 5 s; fra più candidati vince quello con la durata più vicina, poi il punteggio.
- **Biografie e descrizioni (PB-030).** Voce di Wikidata dall'artista (ListenBrainz, poi relazioni di MusicBrainz) o dal gruppo di pubblicazioni; pagina di Wikipedia nella lingua del telefono, poi in inglese; scartate le disambiguazioni; Markdown con fonte e licenza CC BY-SA 4.0.
- **Immagini degli artisti (PB-045).** Dalla voce di Wikidata dell'artista, la proprietà P18 (primo valore); dal nome del file, `imageinfo` di Commons con miniatura larga 1000 px, autore (`Artist`, ridotto a testo) e licenza (`LicenseShortName`). La ricerca gira sul thread delle immagini di `MusicInfoRepository` e risponde a Glide da lì: i thread di Glide, che decodificano anche le copertine locali, non aspettano mai il limite di MusicBrainz. Glide scarica la miniatura con il client che identifica l'app e la conserva nella propria cache, con una chiave nuova (`commons:` + nome) perché le immagini del servizio precedente non ricompaiano. Il credito si mostra sotto la biografia, o da solo se le biografie sono spente. L'immagine scelta dall'utente resta prima, perché il caricatore personalizzato viene scelto prima di questo.
- **Copertine mancanti (PB-043).** Dopo tag, MediaStore e cartella (PB-049), `SongCoverFetcher` cerca il gruppo di pubblicazioni dell'album (artista dell'album, altrimenti primo artista) e scarica il fronte (`front-1200`, perché serve anche al lettore e ad Android Auto). La ricerca gira sul thread delle immagini e risponde a Glide in modo asincrono. Le copertine locali non sono nella cache di Glide, quindi quelle scaricate stanno in `cache/online-covers/` (`OnlineCovers`), un file per album con chiave l'impronta SHA-1 dei nomi confrontati come nell'identificazione; un album senza copertina lascia un segno che vale 30 giorni; la cartella resta sotto i 150 MiB togliendo i file più vecchi; un errore di rete non lascia segni e si riprova la volta dopo. La sessione multimediale legge solo le copertine già scaricate, senza rete, e chiede quella mancante: quando arriva, i metadati del brano corrente si aggiornano. La copertina non si scrive nei file audio.
- **Testi (PB-042).** Solo se il file non ha testo (tag, `.lrc`, `.txt`): il lettore lo legge come prima in un `AsyncTask` e, se non c'è, chiede a `MusicInfoRepository` sul suo thread dei testi, non nell'`AsyncTask`, il cui esecutore seriale è condiviso con la sincronizzazione della libreria. Richiesta `get` di LRCLIB con titolo, primo artista, album e durata in secondi; se non trova (404), una `search` per titolo e artista e la scelta del risultato con la durata più vicina entro 3 s, il sincronizzato a parità. Vince `syncedLyrics`, poi `plainLyrics`; `instrumental` vero dà nessun testo. Le risposte, anche 404, restano nella cache 30 giorni. Il testo arriva solo se il brano è ancora quello corrente; la fonte («LRCLIB») viaggia con il testo (`Lyrics.source`) e la finestra dei testi la mostra.
- **Informazioni sul brano (PB-044).** Dopo l'identificazione, lettura della registrazione con le relazioni di artista e di opera (`inc=artist-credits+releases+isrcs+genres+artist-rels+work-rels+work-level-rels`): prima data di pubblicazione fra le pubblicazioni, compositori e autori del testo dalle relazioni dell'opera, produttori dalle relazioni della registrazione, generi, ISRC, URL della pagina.
- **Cache e limiti.** Un solo client OkHttp con cache su disco di 50 MiB: le risposte riuscite e le 404 si conservano 30 giorni anche se il servizio dice altro, perché questi dati cambiano raramente e così si resta nei limiti dei servizi. Verso MusicBrainz al massimo una richiesta ogni 1,1 s, contata solo per le richieste che vanno in rete; su 503 un solo nuovo tentativo dopo 2 s. Ogni richiesta porta l'identificazione `pianoB/<versione> ( https://github.com/rorenzo/pianoB )`.
- **Concorrenza.** I metodi asincroni girano su un solo thread di sfondo, in ordine; i metodi bloccanti girano sui thread di Glide. Il limite di MusicBrainz è un lucchetto condiviso, quindi vale per entrambi.

Limiti ed errori: un errore di rete, una risposta non riuscita o un JSON inatteso danno `null` e una riga di avviso nel log `MusicInfo`, mai un'eccezione verso la schermata. Nessuna richiesta parte con nomi vuoti o con l'artista sconosciuto. I nomi molto comuni possono dare l'artista sbagliato solo se nome e punteggio coincidono: è il limite accettato dei criteri di PB-030.

Verifica: VER-005, VER-006, VER-014
Decisioni: DEC-011, DEC-013, DEC-014
