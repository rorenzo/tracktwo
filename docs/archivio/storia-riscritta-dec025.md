# Storia riscritta il 13/12/2026 (DEC-025)

Il 13/12/2026 il PO ha scelto l'opzione 2 di [DEC-025](../progetto/decisioni.md): la storia di Vinyl Music Player (3.364 commit fino a `c84e73d5`) è sostituita da un solo commit iniziale, `a37d2c50`, che contiene il sorgente di Vinyl Music Player 1.11.0 a quel commit; storia e autori di Vinyl restano nel [repository originale](https://github.com/VinylMusicPlayer/VinylMusicPlayer). I commit di TrackTwo sono riscritti sopra con lo stesso contenuto, gli stessi autori e le stesse date; dai messaggi sono tolte le righe `Co-Authored-By`, e gli identificativi abbreviati citati nei messaggi puntano ai commit nuovi. Le correzioni di Vinyl si riprendono con `git cherry-pick` dal repository originale, non più con un merge.

Chi ha una copia scaricata prima di quella data, o legge un identificativo vecchio in un documento esterno, trova qui il commit corrispondente. Le citazioni nei documenti del repository sono già riallineate.

| Prima | Dopo | Commit |
|---|---|---|
| `7ebc8d58` | `73261cac` | Fix Android Auto empty library and tracks stalling at a playback error |
| `e1bd70ca` | `3eefa496` | Move on after a stuck track end; shuffle an artist from Android Auto |
| `d2383b99` | `caa8a0d4` | Move on when the player plays silence beyond the end of a track |
| `86796182` | `5dd885c4` | Do not wipe the playlists while the library is not complete |
| `7defbe28` | `54ac487f` | Detect the unreported end of a track about one second after it |
| `7d417246` | `d95ea025` | Changelog: end of track detected about 1 s after it |
| `b6fee269` | `96c8a4a7` | Piano di pianoB e proposta di logo |
| `6ef5561d` | `08dee6bc` | Detect the end of a track also by the time elapsed |
| `8e3b89a5` | `60399eea` | Build tools and libraries to the current stable releases; minSdk 26 |
| `82d49ff1` | `1a6cc565` | pianoB identity: identifier, name, logo, version 1.0.0, play and prova variants |
| `7e5d33d9` | `0a9bd55e` | Receivers registered as not exported; internal broadcasts to our package |
| `36d0186f` | `2bc993eb` | Replace Last.fm with MusicBrainz, ListenBrainz, Wikipedia and Cover Art Archive |
| `bd354ae9` | `eed77ae3` | Target Android 16 (API 36): foreground service type, edge to edge, back |
| `194214cf` | `45c0f473` | Documentation of pianoB 1.0.0; lint baseline |
| `be96d6d6` | `5a4029e1` | CI and docs: unit tests on the debug build only (AGP 9) |
| `ae0e930e` | `20bdc58f` | About screen: pianoB first, Vinyl Music Player credited as the original project |
| `915f1720` | `9135d084` | Project documents of the common process; public README and privacy notice |
| `b39bc20f` | `c25c368b` | Gradle 9.9.4, OkHttp 5.5.1, Okio 3.18.2, licences plugin 7.0.0 (PB-047) |
| `c7ee72c5` | `28c3ce80` | Settings export file and media session named after pianoB (PB-002) |
| `e98f1a62` | `4b0d90e5` | Permissions: audio required, notifications once, no READ_MEDIA_IMAGES (PB-016) |
| `f36976b2` | `8f513ab0` | Online services page with a switch per service; folder covers through a granted folder (PB-041, PB-049) |
| `689a4e65` | `5e162a2e` | Link check of the common process, written for pianoB (VER-004, DEC-018) |
| `b767af32` | `ded7aa3f` | Artist images from Wikimedia Commons; Deezer removed (PB-045, DEC-014) |
| `932528d4` | `01f6030b` | Missing covers from the Cover Art Archive (PB-043) |
| `b5abab3f` | `c0fa4573` | Lyrics from LRCLIB when the file has none (PB-042, DEC-013) |
| `1335abd0` | `5a5d2002` | Song information from MusicBrainz in the details dialog (PB-044) |
| `1ddfd2a5` | `7daf8aa0` | Rename to TrackTwo, identifier com.smallsnap.tracktwo (DEC-020) |
| `738a4a6f` | `228f0862` | API contracts checked against the code (VER-005) |
| `7e339c8c` | `014747d3` | Names normalized at import, in the library only (PB-046, DEC-012) |
| `244655d8` | `a83149fa` | Payoff "Your music. Nothing less!" in the About screen and README (DEC-020) |
| `4a9157ac` | `94a89993` | Material progress indicator, Material slider, ConstraintLayout (PB-048, DEC-015) |
| `6ed5331e` | `f547ea43` | Markdown with commonmark-java in place of Markwon (PB-048, DEC-015) |
| `c4eb3277` | `c7b1dce0` | Introduction and folder guide on ViewPager2, without material-intro (PB-048, DEC-015) |
| `6ce5fc75` | `aedc9ec0` | Drag and swipe with ItemTouchHelper, without advrecyclerview (PB-048, DEC-015) |
| `677faae9` | `b1804bc9` | Parallax headers on standard views, without observablescrollview (PB-048, DEC-015) |
| `fd57c9ad` | `a733f53b` | Fast scroller from zhanghai AndroidFastScroll (PB-048, DEC-015) |
| `55d5c563` | `28f83be9` | Theme colours by TrackTwo, without app-theme-helper (PB-048, DEC-015) |
| `f7df53c5` | `694e5247` | Dialogs of Material Components, without material-dialogs (PB-048, DEC-015) |
| `2fa62256` | `7486ba0b` | Player and queue panels on BottomSheetBehavior, without AndroidSlidingUpPanel (PB-048, SPEC-UI-02) |
| `a28c355e` | `e5cdfaf3` | Changelog of TrackTwo 1.0.0: online services, lyrics, covers, normalization, libraries |
| `fd54da33` | `ee2d3653` | Jetifier off: no dependency uses the support library any more (PB-048) |
| `697438aa` | `79503475` | Architecture: theme package and player panel in the user interface component |
| `323527c1` | `95160f07` | Vitraccia/Subsonic streaming, Android Auto search, About screen (work of 12-13/12) |
| `8583678d` | `c3c72025` | Tags read and written with TagLib, without jaudiotagger (PB-048, DEC-015) |
| `ae4e5d38` | `03e94af0` | Merge the TagLib port: jaudiotagger and JitPack gone (PB-048) |
| `fe1264c4` | `b8d45b56` | Online services: one network call per interceptor, gates rechecked, no false "no cover" (PB-041, PB-043) |
| `178493be` | `5ce0c4a0` | Online services: accents composed in the queries, busy MusicBrainz is not "not found" (PB-043, PB-044) |
| `2e79d100` | `7e1f2826` | Progress views: no redraw while nothing changes (PB-048) |
| `bf30bd47` | `085b6c91` | Dialogs and settings aligned, Italian completed (PB-048) |
| `bead9723` | `6cd9658b` | Changelog and licences page: TagLib and today's fixes (PB-047, PB-048) |
| `fd04e498` | `1a4f2d80` | MusicService.onCreate no longer waits for the queue restore (PB-012) |
| `d42e078f` | `1579a121` | Streaming: the hint points to Impostazioni › Servizi online, not to the phone settings (PB-055) |
| `5f122d35` | `b7f5b0b5` | Licences page: the last library of the report is no longer dropped (PB-004) |
| `34ea9334` | `16c01925` | Public documents without details of the local environment; DEC-025 open (PB-050) |
| `6fa407d3` | `551a23cd` | About: special thanks open with Vito for Vi-Traccia (PB-004) |
