# Informativa sulla privacy di TrackTwo

Aggiornata il 13/12/2026. Vale per l'app TrackTwo (`com.smallsnap.tracktwo` e la variante da installare a mano `com.smallsnap.tracktwo.dev`). *English below.*

TrackTwo non ha account propri, pubblicità, statistiche d'uso né servizi di analisi o di segnalazione automatica degli errori. Libreria locale, playlist, cronologia e impostazioni restano sul telefono. Il collegamento facoltativo a Vi-Traccia o Subsonic usa l'account di quel servizio, inserito dall'utente.

## Servizio streaming (Vi-Traccia o Subsonic)

Se configurato, TrackTwo invia al server HTTPS scelto dall'utente nome utente/email e password per autenticarsi; successivamente token di sessione, ricerche e identificativi dei contenuti richiesti, oltre a IP e identificazione dell'app. Subsonic invia utente e token/salt per richiesta; solo se il server rifiuta i token usa la password codificata esadecimale nei parametri HTTPS (enc: non è cifratura aggiuntiva). Il server può registrare queste richieste secondo le proprie regole. URL e credenziali sono cifrati con una chiave dell'Android Keystore e conservati in un archivio privato escluso dal backup e dall'esportazione delle impostazioni; i token restano in memoria. I riferimenti nella coda non contengono credenziali. Audio e copertine sono nella cache privata, limitata a 256 MiB, rimovibile dalle impostazioni e cancellata alla disconnessione o al cambio del collegamento. Il prossimo brano viene precaricato secondo la coda anche su rete mobile: questo collegamento è distinto dalla politica Wi-Fi dei metadati aperti descritta sotto. Non vengono creati download musicali permanenti nella libreria del telefono.

## Servizi online

Per alcune funzioni TrackTwo interroga servizi web aperti. Ognuno si spegne nelle impostazioni («Servizi online»), e la rete si può limitare al Wi-Fi o escludere del tutto. A ciascun servizio arrivano solo i dati qui sotto, insieme all'indirizzo IP del telefono e all'identificazione dell'app (nome e versione), come per ogni richiesta web.

| Servizio | Per che cosa | Dati inviati |
|---|---|---|
| [MusicBrainz](https://musicbrainz.org) e [ListenBrainz](https://listenbrainz.org) (MetaBrainz Foundation) | riconoscere artisti, album e brani | nomi di artisti e album, titolo e durata del brano |
| [Wikidata](https://www.wikidata.org), [Wikipedia](https://www.wikipedia.org), [Wikimedia Commons](https://commons.wikimedia.org) (Wikimedia Foundation) | biografie, descrizioni degli album, immagini degli artisti | identificativi di Wikidata e titoli delle voci, lingua del telefono |
| [Cover Art Archive](https://coverartarchive.org) (MetaBrainz Foundation e Internet Archive) | copertine mancanti | identificativo MusicBrainz dell'album |
| [LRCLIB](https://lrclib.net) | testi dei brani | titolo, artista, album e durata del brano |

Le risposte si conservano sul telefono fino a 30 giorni per non ripetere le richieste. Le politiche sulla privacy dei servizi: [MetaBrainz](https://metabrainz.org/privacy), [Wikimedia](https://foundation.wikimedia.org/wiki/Policy:Privacy_policy), [Internet Archive](https://archive.org/about/terms.php), [LRCLIB](https://lrclib.net).

## Permessi

- **Musica e audio**: per leggere la musica del telefono.
- **Notifiche**: per la notifica di riproduzione; si può negare.
- **Internet e stato della rete**: per i servizi qui sopra e per rispettare la scelta «solo Wi-Fi».
- **Cartelle scelte dall'utente**: solo se l'utente sceglie la cartella della musica per le copertine nelle cartelle o per modificare i tag.

## Segnalazione dei difetti

La funzione «Segnala un difetto» prepara un testo con modello del telefono, versione di Android e di TrackTwo e lo apre nel browser sulla pagina delle issue di GitHub: si invia solo se l'utente lo pubblica.

## Contatti

[issue del progetto](https://github.com/rorenzo/TrackTwo/issues).

---

## English

TrackTwo has no accounts of its own, ads, usage statistics, analytics or automatic crash reporting. The optional Vi-Traccia or Subsonic connection uses your account on that service. Library, playlists, history and settings stay on the phone. For artist biographies, album descriptions, artist images, missing covers, lyrics and track information TrackTwo queries open web services (MusicBrainz, ListenBrainz, Wikidata, Wikipedia, Wikimedia Commons, Cover Art Archive, LRCLIB), sending only artist and album names, track title and duration, Wikidata identifiers and the phone language, plus the IP address and the app name and version that every web request carries. Each metadata service can be switched off in the settings, and metadata network use can be limited to Wi-Fi or disabled. Answers are cached on the phone for up to 30 days. Permissions: music and audio (to read the music), notifications (playback notification, optional), internet and network state, and folders chosen by the user (folder covers, tag editing). Contact: the project's [GitHub issues](https://github.com/rorenzo/TrackTwo/issues).

Optional Vi-Traccia or Subsonic access sends your credentials to the HTTPS server you configure, then session tokens, search terms and requested content IDs. Credentials are encrypted with Android Keystore and excluded from backup and settings export; tokens stay in memory. Private audio/cover cache is limited to 256 MiB, removable and cleared on logout or account changes. The next queued track is prefetched, including over mobile data; the metadata Wi-Fi policy does not apply to this separate connection. TrackTwo has no accounts of its own.

Subsonic requests use salted tokens, with hex-encoded passwords only if the server explicitly rejects token authentication; HTTPS protects transport. Android Auto/Google Assistant supplies the query and optional artist/album/title to the media service; TrackTwo does not record microphone audio or add a voice recognition provider. The query goes to the configured streaming server when searched remotely. GitHub and PayPal links open externally only after a tap, with their own privacy policies; no payment is made by TrackTwo.

I comandi vocali sono ricevuti dalla sessione multimediale Android: TrackTwo non registra il microfono e non aggiunge un servizio di riconoscimento. La query ricevuta dall’assistente viene inviata al server configurato se cercata nel remoto. I link GitHub e PayPal si aprono nel browser su azione dell’utente, secondo le loro informative; TrackTwo non esegue pagamenti.
