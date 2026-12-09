# pianoB

[![License: GPL v3](https://img.shields.io/badge/License-GPL%20v3-blue.svg)](LICENSE.txt)

**pianoB** è il lettore musicale personale del PO: musica locale, anche in Android Auto. È una versione modificata di [Vinyl Music Player](https://github.com/VinylMusicPlayer/VinylMusicPlayer) (a sua volta derivato da [Phonograph](https://github.com/kabouzeid/Phonograph)), cambiata dall'08/12/2026 e distribuita con la stessa licenza, GNU GPL v3 ([LICENSE.txt](LICENSE.txt)). Gli autori e i collaboratori di Vinyl sono citati nella schermata Informazioni dell'app.

## Indice del progetto

- Piano, requisiti (PB-…), decisioni (DEC-…) e procedure di verifica (VER-…): [docs/piano-pianob.md](docs/piano-pianob.md)
- Novità per versione: [CHANGELOG.md](CHANGELOG.md) (la stessa copia è in `app/src/main/assets/`, mostrata dall'app)
- Logo e icone: [docs/grafica/](docs/grafica/), generate da [script/build-icons.py](script/build-icons.py)
- Deploy: [docs/deploy.md](docs/deploy.md)
- Processo comune del PO: `processo-sviluppo.md` (adozione per passi, ancora da fare: fase 0 del piano)

## Che cosa fa in più di Vinyl 1.11.0

- Android Auto anche con l'app mai aperta: libreria caricata dal servizio, playlist protette mentre la libreria si carica (PB-020, PB-022).
- Fine del brano rilevata entro circa 1 s anche quando il lettore della piattaforma non la segnala (PB-021).
- «Shuffle artist» in Android Auto (PB-023).
- Biografie, descrizioni degli album e copertine da MusicBrainz, ListenBrainz, Wikipedia e Cover Art Archive, al posto di Last.fm (PB-030).
- Android 16 (API 36), Android 8 come minimo (PB-010, PB-011).

## Build

Strumenti: Gradle 9.9.3 (wrapper), Android Gradle Plugin 9.5.3, Kotlin 2.5.0, SDK 37 per la compilazione. Gradle gira con un JDK dal 17 in su (provato con il 25).

| Variante | Comando | Uscita | Firma |
|---|---|---|---|
| `prova` (PB-008): `com.smallsnap.pianob.prova`, nome «pianoB prova», icona arancione | `./gradlew assembleProvaDebug` | `app/build/outputs/apk/prova/debug/pianoB-1.0.0-prova-debug.apk` | chiave di debug della macchina (`~/.android/debug.keystore`) |
| `prova` ottimizzata (R8) | `./gradlew assembleProvaRelease` | `app/build/outputs/apk/prova/release/` | chiave di debug |
| `play` (PB-006): `com.smallsnap.pianob`, per Google Play | `./gradlew bundlePlayRelease` | `app/build/outputs/bundle/playRelease/` | chiave di caricamento da `upload-keystore.properties` (mai nel repository); senza, il bundle non è firmato |

Test e controlli: `./gradlew testProvaDebugUnitTest testProvaReleaseUnitTest lintProvaDebug`. Il lint confronta con [app/lint-baseline.xml](app/lint-baseline.xml): segnala solo i rilievi nuovi.

Il file della chiave di caricamento ha quattro righe (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`); il percorso predefinito è `upload-keystore.properties` alla radice, oppure `-Ppianob.uploadKeystore=<file>`.

Le icone si rigenerano dal logo con `python3 -I script/build-icons.py` (serve `rsvg-convert`).

## Servizi esterni

Nessuna chiave. L'app chiede biografie e descrizioni a MusicBrainz, ListenBrainz, Wikidata e Wikipedia, le copertine al Cover Art Archive e le immagini degli artisti a Deezer, inviando solo nomi di artisti e album. I testi di Wikipedia sono mostrati con fonte e licenza (CC BY-SA 4.0).

Immagine dell'album predefinita: [Virginia State Parks](https://www.flickr.com/photos/vastateparksstaff/38645226714/) (CC BY 2.0).
