# TrackTwo

*Your music. Nothing less!*

[![License: GPL v3](https://img.shields.io/badge/License-GPL%20v3-blue.svg)](LICENSE.txt)
[![Buy me a beer](https://img.shields.io/badge/%F0%9F%8D%BA%20Buy%20me%20a%20beer-PayPal-ffc439?logo=paypal&logoColor=003087)](https://paypal.me/roreapak)

**TrackTwo** è un lettore musicale per Android, libero e senza pubblicità, per la musica salvata sul telefono, anche in Android Auto, con ricerca e comandi vocali per libreria locale e servizio streaming configurato.

È nato l'08/12/2026 come fork di [Vinyl Music Player](https://github.com/VinylMusicPlayer/VinylMusicPlayer), a sua volta derivato da [Phonograph](https://github.com/kabouzeid/Phonograph), e da lì evolve per conto proprio: Android 16, Android Auto più affidabile, servizi aperti e senza chiavi per i metadati (MusicBrainz, ListenBrainz, Wikipedia, Wikimedia Commons, Cover Art Archive, LRCLIB), ognuno con il suo interruttore, e collegamento facoltativo a Vitraccia o Subsonic in streaming con ricerca e cache del successivo, testi dei brani, copertine mancanti, nomi della libreria normalizzati e librerie mantenute. Ringraziamo gli autori di Vinyl e di Phonograph, citati nella schermata Informazioni dell'app, e Vito per Vi-Traccia. Il primo commit contiene il sorgente di Vinyl Music Player 1.11.0; la sua storia e i suoi autori sono nel repository originale (DEC-025). Alcune parti del codice sono state riviste con gli assistenti Codex e Claude. Fino al 12/12/2026 il progetto si chiamava pianoB (DEC-020).

## In English

TrackTwo is a free, ad-free music player for Android for the music stored on the phone, Android Auto included. It started on 8 December 2026 as a fork of [Vinyl Music Player](https://github.com/VinylMusicPlayer/VinylMusicPlayer) (itself derived from [Phonograph](https://github.com/kabouzeid/Phonograph)) and has been evolving on its own since then: Android 16 support, a more reliable Android Auto, open metadata services without API keys (MusicBrainz, ListenBrainz, Wikipedia, Wikimedia Commons, Cover Art Archive, LRCLIB), each with its own switch, plus optional Vitraccia or Subsonic streaming, search and next-track prefetch, lyrics, missing covers, normalized library names and maintained libraries. The first commit holds the source of Vinyl Music Player 1.11.0; its history and authors are in the original repository. Some parts of the code were reviewed with the Codex and Claude assistants.

Build with `./gradlew assembleProvaDebug` (JDK 17 or later, Android SDK platform 37). Licence: GNU GPL v3 or later ([LICENSE.txt](LICENSE.txt)). The project documents are in Italian; issues and pull requests are welcome in English or Italian.

## Che cosa fa

- Libreria dalla musica del telefono, per album, artisti, generi, cartelle e playlist; code, cronologia, più ascoltati; editor dei tag; widget; temi e colori a scelta; esportazione delle impostazioni e delle playlist.
- Streaming Vitraccia e Subsonic: URL HTTPS e credenziali nelle impostazioni, riconoscimento del servizio, artisti → album → brani, ricerca e Back con contesto conservato. Stessa coda del lettore e cache predittiva del successivo (256 MiB), anche in Android Auto e tramite azioni vocali. La prova dell’istanza del 13/12 conferma audio Range 206 e copertine 200; il gateway Subsonic della stessa istanza resta da riprovare per un errore a valle (VER-017).
- Android Auto anche con l'app mai aperta, con «Shuffle artist» nella pagina di un artista; fine dei brani rilevata anche quando il lettore di sistema non la segnala.
- Biografie degli artisti e descrizioni degli album da Wikipedia, immagini degli artisti da Wikimedia Commons, copertine mancanti dal Cover Art Archive, testi da LRCLIB, informazioni sui brani da MusicBrainz. Nessuna chiave e nessun account; ogni servizio si spegne nelle impostazioni e la rete si limita al Wi-Fi o si esclude del tutto.
- Nomi di artisti, album e titoli puliti e resi coerenti all'importazione, senza modificare i file.

Che cosa va ai servizi online e perché: [PRIVACY.md](PRIVACY.md).

## Compilare e provare

Servono un JDK dal 17 in su (provato con il 25) e l'SDK Android con la piattaforma 37. Gradle si scarica da solo con il wrapper; le versioni di strumenti e librerie stanno in [gradle/libs.versions.toml](gradle/libs.versions.toml).

| Variante | Comando | Uscita | Firma |
|---|---|---|---|
| `prova`: `com.smallsnap.tracktwo.prova`, nome «TrackTwo», icona arancione, si installa accanto a quella di Play | `./gradlew assembleProvaDebug` | `app/build/outputs/apk/prova/debug/` | chiave di debug della macchina |
| `prova` ottimizzata (R8) | `./gradlew assembleProvaRelease` | `app/build/outputs/apk/prova/release/` | chiave di debug |
| `play`: `com.smallsnap.tracktwo`, per Google Play | `./gradlew bundlePlayRelease` | `app/build/outputs/bundle/playRelease/` | chiave di caricamento da `upload-keystore.properties`, mai nel repository; senza, il bundle non è firmato |

Verifiche, le stesse del flusso CI ([.github/workflows/ci.yml](.github/workflows/ci.yml)):

```
./gradlew testProvaDebugUnitTest lintProvaDebug assembleProvaDebug assembleProvaRelease bundlePlayRelease
python3 -I script/tracciabilita.py --check
python3 -I script/verifica-repository.py tutto
```

Il lint confronta con [app/lint-baseline.xml](app/lint-baseline.xml) e segnala solo i rilievi nuovi. Una versione si riproduce dal suo commit: il nome della variante `prova` contiene commit e ora della build. Le icone si rigenerano dal logo con `python3 -I script/build-icons.py` (serve `rsvg-convert`), crediti e licenze con `script/build-credits-page` e `script/build-licenses-page`.

## Contribuire

Segnalazioni e proposte nelle [issue](https://github.com/rorenzo/TrackTwo/issues); le pull request sono benvenute. Ogni modifica porta i suoi test e passa le verifiche qui sopra; requisiti, decisioni e procedure di verifica stanno nei documenti del progetto (sotto). Il namespace Java resta `com.poupa.vinylmusicplayer`, così le correzioni di Vinyl si possono ancora riprendere (DEC-007).

## Licenza

TrackTwo è software libero: GNU General Public License v3 o successiva ([LICENSE.txt](LICENSE.txt)). Copyright © 2026 rorenzo per le modifiche di TrackTwo; il codice di Vinyl Music Player e di Phonograph resta dei rispettivi autori, con i loro avvisi nei file. I componenti di terze parti hanno le proprie licenze, elencate nell'app (Informazioni → Licenze). L'immagine dell'album predefinita è di [Virginia State Parks](https://www.flickr.com/photos/vastateparksstaff/38645226714/) (CC BY 2.0); i testi di Wikipedia sono CC BY-SA 4.0; le immagini di Wikimedia Commons hanno la licenza indicata accanto a ciascuna.

## Indice del progetto

Il progetto segue il processo comune del PO (`processo-sviluppo.md`, v1.2 del 06/12/2026). Documenti in italiano (PROC-16).

| Documento | Dove |
|---|---|
| Requisiti (`PB-nnn`) | [docs/progetto/requisiti.md](docs/progetto/requisiti.md) |
| Architettura, interfacce (`IF-nn`), matrice di progetto | [docs/progetto/architettura.md](docs/progetto/architettura.md) |
| Specifiche di dettaglio (`SPEC-…`) | [docs/progetto/specifiche/](docs/progetto/specifiche/) |
| Contratti delle API (OpenAPI in sintassi JSON, specifiche di interfaccia) | [docs/progetto/interfacce/](docs/progetto/interfacce/) |
| Verifica locale streaming/UI del 13/12/2026 | [docs/progetto/verifica-streaming-20261213.md](docs/progetto/verifica-streaming-20261213.md) |
| Verifica e validazione (`VER-nnn`) | [docs/progetto/test.md](docs/progetto/test.md) |
| Evidenze (`RAP-…`) | [docs/progetto/evidenze/](docs/progetto/evidenze/) |
| Decisioni (`DEC-nnn`) | [docs/progetto/decisioni.md](docs/progetto/decisioni.md) |
| Lavoro da fare e fatto | [docs/progetto/todo.md](docs/progetto/todo.md), [docs/progetto/done.md](docs/progetto/done.md) |
| Novità per versione | [CHANGELOG.md](CHANGELOG.md), la stessa copia mostrata dall'app |
| Logo e icone | [docs/grafica/](docs/grafica/) |
| Archivio | [docs/archivio/indice.md](docs/archivio/indice.md) |

Deploy: docs/deploy.md

**Scopo e confini.** Lettore della musica locale e, su richiesta del PO del 12/12/2026, dei servizi Vitraccia e Subsonic in streaming con account configurato dall'utente; distribuito come sorgente su GitHub e, in privato, nella traccia di test interno di Google Play. Fuori dal perimetro: download musicali permanenti, pubblicazione in produzione su Play, F-Droid.

**Ruoli.** Il PO (rorenzo) approva requisiti, perimetro e decisioni di prodotto e fa il push; lo sviluppo, persone o agenti, propone e realizza e registra le scelte tecniche (PROC-15).

**Rischi e ipotesi principali.** I layout si verificano anche su emulatore locale ([procedura](docs/emulatore.md), VER-019); telefono (VER-010) e assistente/auto reale (VER-011) completano il collaudo. La sostituzione delle librerie abbandonate tocca molte schermate (PB-048, PB-017). I servizi aperti possono cambiare o limitare le richieste: i contratti sono verificati contro il codice (VER-005) e ogni errore dà solo un dato mancante. Le norme di Play su permessi e servizi in primo piano possono bloccare il caricamento (PB-016, VER-013).

**Adattamenti.** I contratti OpenAPI sono scritti in sintassi JSON, che è YAML valido, con estensione `.openapi.yaml`: si leggono senza librerie esterne. Il controllo dei collegamenti è scritto per TrackTwo (DEC-018). Le cartelle degli strumenti si chiamano `script/` come in Vinyl.

**Adozione del processo.** Baseline `20bdc58f`; passo 1 (registri e controllo) fatto il 12/12/2026; elenco delle lacune in [docs/progetto/lacune.json](docs/progetto/lacune.json). Identificativi già in uso e mantenuti: `PB-`, `DEC-`, `VER-` del piano archiviato.

## Collegare un servizio streaming

Impostazioni → Servizi online → Collegamento a servizio di streaming online: inserire URL HTTPS, utente/email e password, poi verificare e salvare. TrackTwo riconosce Vitraccia, altrimenti verifica Subsonic; il menu Ascolto assume il nome del servizio. Artisti → album → brani, ricerca e Indietro conservano il contesto. Il servizio configurato è disponibile anche nella libreria di Android Auto; le azioni vocali cercano nel locale e nel remoto («riproduci U2 su TrackTwo»). Cache del successivo, quota e uso della rete in [PRIVACY.md](PRIVACY.md); svuotamento e disconnessione nelle stesse impostazioni.

Il nome visibile è **TrackTwo** anche nella variante `prova`; applicationId, firma, icona arancione e identificazione della build di prova restano distinti per gli aggiornamenti. I layout vengono controllati anche con [emulatore locale](docs/emulatore.md).

[🍺 Buy me a beer](https://paypal.me/roreapak): sostegno facoltativo allo sviluppo via PayPal, senza importo preimpostato. Lo stesso link è nella schermata Informazioni e nel pulsante Sponsor di GitHub.
