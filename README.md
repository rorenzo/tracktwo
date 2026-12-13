# TrackTwo

*Your music. Nothing less!*

[![License: GPL v3](https://img.shields.io/badge/License-GPL%20v3-blue.svg)](LICENSE.txt)
[![Buy me a beer](https://img.shields.io/badge/%F0%9F%8D%BA%20Buy%20me%20a%20beer-PayPal-ffc439?logo=paypal&logoColor=003087)](https://paypal.me/roreapak)

**TrackTwo** è un lettore musicale per Android, libero e senza pubblicità. Suona la musica salvata sul telefono, anche in Android Auto, e, se lo si desidera, una libreria in streaming Vi-Traccia o Subsonic.

È un fork di [Vinyl Music Player](https://github.com/VinylMusicPlayer/VinylMusicPlayer), a sua volta derivato da [Phonograph](https://github.com/kabouzeid/Phonograph), modificato dall'08/12/2026 ed evoluto per conto proprio.

## Che cosa fa

- Libreria della musica del telefono per album, artisti, generi, cartelle e playlist; coda, cronologia e brani più ascoltati; editor dei tag; widget; temi e colori a scelta; esportazione di impostazioni e playlist.
- Android Auto, anche con l'app mai aperta sul telefono, con ricerca e comandi vocali per la libreria locale e per quella in streaming.
- Streaming facoltativo da Vi-Traccia o Subsonic con il proprio account: artisti, album e brani, ricerca, e il brano successivo scaricato in anticipo in una cache privata.
- Testi dei brani da LRCLIB, biografie degli artisti e descrizioni degli album da Wikipedia, immagini degli artisti da Wikimedia Commons, copertine mancanti dal Cover Art Archive, informazioni sui brani da MusicBrainz. Nessuna chiave e nessun account: ogni servizio si spegne nelle impostazioni e la rete si può limitare al Wi-Fi.
- Nomi di artisti, album e titoli resi coerenti all'importazione, senza modificare i file.

Che cosa va ai servizi online e perché: [PRIVACY.md](PRIVACY.md).

## Collegare un servizio streaming

Impostazioni → Servizi online → Collegamento a servizio di streaming online: indirizzo HTTPS del servizio, utente e password, poi «Verifica e salva». TrackTwo riconosce da solo Vi-Traccia o Subsonic e mostra il nome del servizio nel menu. Dalla stessa pagina si svuota la cache e si toglie il collegamento.

## Compilare

Servono un JDK 17 o successivo e l'SDK Android con la piattaforma 37; Gradle si scarica da solo con il wrapper. Le versioni di strumenti e librerie stanno in [gradle/libs.versions.toml](gradle/libs.versions.toml).

| Variante | Comando | Uscita |
|---|---|---|
| `dev`: `com.smallsnap.tracktwo.dev`, icona arancione, si installa accanto alla versione di Google Play; firmata con la chiave di debug | `./gradlew assembleDevDebug`, oppure `assembleDevRelease` (ottimizzata) | `app/build/outputs/apk/dev/` |
| `play`: `com.smallsnap.tracktwo`, per Google Play | `./gradlew bundlePlayRelease` | `app/build/outputs/bundle/playRelease/` |

La chiave di caricamento per Google Play si legge da `upload-keystore.properties`, che non sta nel repository: senza, il bundle non è firmato. La versione della variante `dev` contiene il commit e l'ora della build, così ogni APK si riconduce al suo sorgente.

Verifiche, le stesse del flusso CI ([.github/workflows/ci.yml](.github/workflows/ci.yml)):

```
./gradlew testDevDebugUnitTest lintDevDebug assembleDevDebug assembleDevRelease bundlePlayRelease
python3 -I script/tracciabilita.py --check
python3 -I script/verifica-repository.py tutto
```

Il lint segnala solo i rilievi nuovi rispetto a [app/lint-baseline.xml](app/lint-baseline.xml). Le icone si rigenerano dal logo con `python3 -I script/build-icons.py` (serve `rsvg-convert`), crediti e licenze con `script/build-credits-page` e `script/build-licenses-page`.

## Contribuire

Segnalazioni e proposte nelle [issue](https://github.com/rorenzo/TrackTwo/issues); le pull request sono benvenute, con i loro test e le verifiche qui sopra superate. Il namespace Java resta `com.poupa.vinylmusicplayer`, così le correzioni di Vinyl si possono ancora riprendere.

## Licenza e ringraziamenti

TrackTwo è software libero: GNU General Public License v3 o successiva ([LICENSE.txt](LICENSE.txt)). Copyright © 2026 rorenzo per le modifiche di TrackTwo; il codice di Vinyl Music Player e di Phonograph resta dei rispettivi autori, con i loro avvisi nei file. Il primo commit contiene il sorgente di Vinyl Music Player 1.11.0; storia e autori di Vinyl sono nel repository originale. I componenti di terze parti hanno le proprie licenze, elencate nell'app (Informazioni → Licenze). L'immagine dell'album predefinita è di [Virginia State Parks](https://www.flickr.com/photos/vastateparksstaff/38645226714/) (CC BY 2.0); i testi di Wikipedia sono CC BY-SA 4.0; le immagini di Wikimedia Commons hanno la licenza indicata accanto a ciascuna.

Grazie agli autori di Vinyl Music Player e di Phonograph, e a Vito per Vi-Traccia. Alcune parti del codice sono state riviste con gli assistenti Codex e Claude.

[🍺 Buy me a beer](https://paypal.me/roreapak): sostegno facoltativo via PayPal, senza importo preimpostato.

## In English

TrackTwo is a free, ad-free music player for Android: the music stored on the phone, Android Auto included, and optionally a Vi-Traccia or Subsonic streaming library. It is a fork of [Vinyl Music Player](https://github.com/VinylMusicPlayer/VinylMusicPlayer), itself derived from [Phonograph](https://github.com/kabouzeid/Phonograph), modified since 8 December 2026 and evolving on its own. Lyrics, artist biographies and images, missing covers and song information come from open services without API keys, each with its own switch.

Build with `./gradlew assembleDevDebug` (JDK 17 or later, Android SDK platform 37). Licence: GNU GPL v3 or later ([LICENSE.txt](LICENSE.txt)). Thanks to the authors of Vinyl Music Player and Phonograph, and to Vito for Vi-Traccia; some parts of the code were reviewed with the Codex and Claude assistants. The project documents are in Italian; issues and pull requests are welcome in English or Italian.

## Documenti del progetto

Requisiti, decisioni, procedure di verifica e rapporti sono collegati fra loro; `script/tracciabilita.py` controlla i collegamenti.

| Documento | Dove |
|---|---|
| Requisiti (`PB-nnn`) | [docs/progetto/requisiti.md](docs/progetto/requisiti.md) |
| Architettura, interfacce (`IF-nn`), matrice di progetto | [docs/progetto/architettura.md](docs/progetto/architettura.md) |
| Specifiche di dettaglio (`SPEC-…`) | [docs/progetto/specifiche/](docs/progetto/specifiche/) |
| Contratti delle API | [docs/progetto/interfacce/](docs/progetto/interfacce/) |
| Verifica e validazione (`VER-nnn`) | [docs/progetto/test.md](docs/progetto/test.md), prove su emulatore in [docs/emulatore.md](docs/emulatore.md) |
| Rapporti (`RAP-…`) | [docs/progetto/evidenze/](docs/progetto/evidenze/) |
| Decisioni (`DEC-nnn`) | [docs/progetto/decisioni.md](docs/progetto/decisioni.md) |
| Lavoro da fare e fatto | [docs/progetto/todo.md](docs/progetto/todo.md), [docs/progetto/done.md](docs/progetto/done.md) |
| Novità per versione | [CHANGELOG.md](CHANGELOG.md), la stessa copia mostrata dall'app |
| Logo e icone | [docs/grafica/](docs/grafica/) |
| Archivio | [docs/archivio/indice.md](docs/archivio/indice.md) |

Deploy: docs/deploy.md

**Scopo e confini.** Lettore della musica del telefono e di una libreria in streaming con l'account dell'utente, per Android e Android Auto; sorgente su GitHub, distribuzione con Google Play. Non scarica musica in modo permanente e non è distribuito su F-Droid.

**Ruoli.** Il manutentore, rorenzo, approva requisiti, perimetro e decisioni; le modifiche arrivano con i loro test, come commit o pull request.

**Rischi e ipotesi.** Molte schermate sono state riscritte per sostituire librerie non più mantenute; i servizi aperti possono cambiare o limitare le richieste, e un loro errore toglie solo un dato; le regole di Google Play su permessi e servizi in primo piano possono chiedere modifiche.

**Adattamenti.** I contratti OpenAPI sono scritti in sintassi JSON, che è YAML valido, con estensione `.openapi.yaml`, così si leggono senza librerie esterne; il controllo dei collegamenti è scritto per TrackTwo; gli strumenti stanno in `script/` come in Vinyl.

**Adozione.** Registri e controllo dei collegamenti dal 12/12/2026, baseline `20bdc58f`; elenco delle lacune in [docs/progetto/lacune.json](docs/progetto/lacune.json).
