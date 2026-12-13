# Specifiche della libreria

Area `LIB`. Ultimo assegnato: SPEC-LIB-01

### SPEC-LIB-01 · Normalizzazione dei nomi all'importazione

Requisiti: PB-046
Baseline: 20bdc58f
Stato: proposta

Scopo: mostrare artisti, album e titoli con una grafia pulita e coerente senza modificare i file, a costo trascurabile durante l'importazione.

Struttura:
- `app/src/main/java/com/poupa/vinylmusicplayer/discog/tagging/NameNormalizer.java`: regole sul singolo testo, in funzioni pure;
- `app/src/main/java/com/poupa/vinylmusicplayer/discog/tagging/NameCanonicalizer.java`: grafia già presente per artista e album, per chiave di confronto;
- `app/src/main/java/com/poupa/vinylmusicplayer/discog/Discography.java`: `addSong` applica le regole a ogni brano importato, sotto il lucchetto della cache;
- `app/src/main/java/com/poupa/vinylmusicplayer/util/PreferenceUtil.java`: interruttore `normalize_names`;
- `app/src/main/res/xml/pref_library.xml` e `app/src/main/java/com/poupa/vinylmusicplayer/ui/activities/SettingsActivity.java`: l'interruttore nelle impostazioni della libreria e la nuova sincronizzazione completa quando cambia.

Interfacce:
- ingresso: il brano con i valori letti da MediaStore e dai tag (`TagExtractor`);
- uscita: lo stesso brano con `title`, `albumName`, `artistNames`, `albumArtistNames` normalizzati, registrato nella cache e nel database;
- configurazione: `normalize_names`, acceso di predefinito, esportabile; cambiarlo avvia una nuova sincronizzazione completa della libreria;
- precondizione: chiamata con il lucchetto della cache tenuto (come oggi `addSong`).

Dipendenze: usa `java.text.Normalizer`; è usata da `Discography.addSong`. Il resto di TrackTwo vede solo i valori normalizzati; l'editor dei tag legge i file.

Comportamento:
- **Testo (sempre, anche con l'interruttore spento).** Forma Unicode NFC, come già faceva Vinyl.
- **Pulizia (interruttore acceso).** Caratteri di controllo (`\p{Cc}`) e spazio di larghezza zero trasformati in spazi, perché separano più spesso due parole che nessuna; gli altri caratteri di formato (`\p{Cf}`: trattino facoltativo, BOM, marcatori di direzione, word joiner) tolti, perché stanno dentro le parole; restano i caratteri di unione e non unione di larghezza zero (ZWJ, ZWNJ), che fanno parte della grafia nelle scritture indiane, persiana e araba e nelle sequenze di emoji; spazi Unicode trasformati in spazio semplice; spazi ai bordi tolti e ripetuti ridotti a uno.
- **«feat.».** Nel titolo e negli artisti le forme `ft`, `ft.`, `feat`, `feat.`, `featuring` (maiuscole comprese) seguite da uno spazio diventano `feat.`; solo come parola intera, preceduta da spazio o parentesi aperta, così «Aftermath» o «Defeat» restano intatti.
- **Artisti ospiti.** Un nome di `artistNames` della forma `A feat. B` diventa due nomi, `A` e `B`; `B` può contenere `, ` e ` & `, che lo separano ulteriormente solo dentro la parte dopo «feat.». `albumArtistNames` non si divide. Nomi ripetuti si tolgono mantenendo l'ordine.
- **Numero di traccia nel titolo.** Se il titolo comincia con il numero di traccia del brano (`trackNumber % 1000`), con o senza zeri iniziali, seguito da `-`, `.` o `_` (con o senza spazi attorno), e ciò che resta contiene almeno una lettera, il prefisso si toglie. Il solo spazio non basta, e serve una lettera, perché «7 Seconds» e «2.0» sono titoli veri.
- **Grafia canonica.** La chiave di confronto è il testo pulito, senza accenti (NFD senza segni diacritici), in minuscolo, con apostrofi tipografici uguali a `'`. Per ogni chiave di artista resta la prima grafia vista; per il nome dell'album la chiave comprende l'identificativo dell'album di MediaStore, quindi l'unificazione avviene solo dentro lo stesso album. Le grafie si registrano anche per i brani caricati dal database all'avvio, così una nuova importazione si allinea a quelle già presenti.
- **Costo.** Lineare nel numero di brani, nessuna allocazione per brano oltre alle stringhe risultanti; mappe in memoria delle chiavi viste.

Limiti ed errori: i nomi con «&» nel campo artista restano interi (gruppi come «Simon & Garfunkel»), ma dopo «feat.» la «&» separa gli ospiti: «A feat. Simon & Garfunkel» dà due ospiti, perché «A feat. B & C» è la forma comune per due ospiti; un nome ospite scritto senza «feat.» non viene riconosciuto. La libreria d'origine riunisce gli album con lo stesso nome e lo stesso artista principale: dopo la pulizia anche due nomi diversi solo per spazi o caratteri invisibili contano come lo stesso nome, quindi due album di sistema che differiscono solo così diventano uno (rilievo della revisione del 13/12/2026, da confermare col PO). Una grafia sbagliata importata per prima diventa quella canonica finché la libreria non si risincronizza dopo la correzione del file.

Verifica: VER-007, VER-015
Decisioni: DEC-012
