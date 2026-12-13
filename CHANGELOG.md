# Changelog

## [TrackTwo 1.0.0] - not released yet

*Your music. Nothing less!*

TrackTwo started as a fork of Vinyl Music Player 1.11.0 (GNU GPL v3) and evolves on its own; it was called pianoB in its first days. Changes since Vinyl 1.11.1:

### Features

* Optional Vi-Traccia and Subsonic streaming: HTTPS server and credentials in settings, automatic service detection, artists/albums/tracks and search, private 256 MiB cache and next-track prefetch.
* External catalogs are available in Android Auto. Voice play/prepare requests resolve artists, albums and songs in both the local and configured remote library; newer choices and Pause cancel pending selections.
* About: readable name and motto, a concise description, improvements over Vinyl, GitHub links for rorenzo, and a PayPal "Buy me a beer" link also available in the README and GitHub funding button.

* New name, icon and identifier (com.smallsnap.tracktwo): TrackTwo can be installed next to Vinyl.
* Artist biographies and album descriptions come from Wikipedia, found through MusicBrainz and ListenBrainz, in the language of the device or in English, with their source and licence. Album covers in the tag editor come from the Cover Art Archive. Last.fm is no longer used, and no API key is needed.
* Android 16 support: edge to edge display, predictive back, media playback service declared as such.
* Settings › Online services: the network to use (always, only Wi-Fi, never) and a switch for each service; each names the service and what it receives. With a switch off, or with "never", that service gets no request.
* Lyrics from LRCLIB for songs without lyrics in the file, synchronized when available; the lyrics dialog names the source.
* Missing album covers from the Cover Art Archive, in lists, player, notification and Android Auto; kept on the phone, audio files untouched.
* Song details show information from MusicBrainz: first release, songwriters, producers, genres, ISRC, link to the recording.
* Artist images from Wikimedia Commons, with author and licence shown under the biography. Deezer is no longer used.
* Names normalized when the library is imported (spaces, invisible characters, "feat.", guest artists, track numbers repeated in titles, spellings of the same artist), in the library only: files are never changed. A setting turns it off.
* Covers in the album folders (cover.jpg, folder.jpg, album.jpg) read through a music folder chosen once in the settings, now that the app asks no permission on images.

### Fixes

* Streaming navigation keeps its hierarchy, search query, results and scroll position when going Back, resuming or rotating the phone.

* Android Auto: the end of a track is now detected also by the time elapsed, when the player reports neither the end nor a position beyond it. Seen with FLAC files played through the hardware decoder: silence until the user picked another track.
* Playback started from Android Auto or a media button with the app closed gets the audio focus on Android 15 and later.
* Online lookups work for names with accents ("Für Elise", "Perché"): they were sent decomposed and MusicBrainz and LRCLIB found nothing.
* When MusicBrainz is busy, song details say to try again later instead of "not found".
* No more redraws of the progress bar while the music is paused: the main screen drew a few frames a second for nothing.
* Italian translation completed (57 strings were in English) and typos fixed; dates in song details follow the device language.
* Biography and description dialogs have their margins back; settings categories are aligned with their entries.
* The queue of the card player sits where it should, closed and open, and a panel left open is closed again by a tap outside it after a rotation.
* Tags and covers of songs on an SD card are saved on Android 8 to 10 through the folder granted in the guide; leaving the folder picker or the guide no longer crashes or hides the save button.
* Queue: a drag moves the song that was dragged even if the queue changes meanwhile, and Undo after a swipe no longer crashes when the queue got shorter.
* Sleep timer: Cancel stops the timer also after "finish last song" was toggled, and no longer appears without a timer.
* Colour chooser: Done does nothing with an invalid custom colour, and rotation keeps the colour being typed.
* Names in Indic, Persian and Arabic scripts keep their joiners; soft hyphens and direction marks are removed instead of becoming spaces.
* The notification permission is asked once also when audio access was already granted.
* Streaming: a stalled login no longer blocks the next track, a server sending shorter ranges no longer cuts tracks, error pages are never cached as audio, and gapless playback fetches blocks evicted from the cache.
* Broadcast receivers are registered as not exported, and internal messages stay inside the app: required on Android 14 and later, and no interference with Vinyl installed on the same phone.

### Changes

* Requires Android 8.0 or later.
* Permissions: only music and audio are required; notifications are asked once and can be refused; no permission on images. A refused permission is explained, with a link to the app settings once Android stops asking.
* Abandoned libraries replaced with maintained components (material-dialogs, app-theme-helper, AndroidSlidingUpPanel, advrecyclerview, RecyclerView-FastScroll, android-observablescrollview, material-intro, materialprogressbar, SeekArc, Markwon, percentlayout, jaudiotagger): dialogs, player panel, queue drag and swipe, fast scroller, introduction and colour chooser look slightly different. Tags are read and written with TagLib instead of jaudiotagger (no longer maintained): the app is about 15 MB because it carries TagLib for four processor families. Tools and libraries at their current versions (Gradle 9.9.4, OkHttp 5.5.1).
* Exported settings are saved as tracktwo-settings_<date>.
* "Rate on Google Play" is removed; the About screen links to the source of TrackTwo and credits Vinyl Music Player.
* About screen: the author of TrackTwo comes first, and the maintainers of Vinyl Music Player are credited as those of the original project; the thanks name Vito for Vi-Traccia and Adrien Poupa, author of Vinyl Music Player. The licence list names TrackTwo and the libraries it uses today.

---

# Vinyl Music Player changelog

## [1.11.1] - 2026-12-05

### Features

* Android Auto: the page of an artist starts with a "Shuffle artist" item, to play all the songs of the artist in random order (as from the artist page of the app).

### Fixes

* Android Auto: the music library is now available when the app is started from the car without having been opened on the phone first. The same applies when the app is started by a media button or a widget. The lists shown in the car are refreshed once the library is synced.
* The playlists, the listening history and the saved queue are no longer wiped when the app is started without its UI, e.g. by Android Auto (the library was then considered empty, and all its songs as removed). Same protection while the library is being reset.
* Tracks failing at their very end, typically MP3 files with a malformed tail, no longer stall the playback in silence while the elapsed time keeps running: the player moves to the next track. In gapless mode, the pre-buffered next track is now started. If the player does not report the end of a track (stuck at its end, or playing silence beyond it, as seen in Android Auto with FLAC files), the next track is started about 1 s after its end, when nothing can be left to play (exact duration, or audio output stopped), within 10 s otherwise.
* A next track that fails while being pre-buffered (gapless mode) no longer stops the current track.
* After a few tracks in a row that cannot be played at all, the playback stops instead of looping through the queue.

## Earlier versions

The earlier versions are those of Vinyl Music Player, described in its own repository.
