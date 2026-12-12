# Specifiche della libreria

Area `LIB`. Ultimo assegnato: SPEC-LIB-01

### SPEC-LIB-01 · Normalizzazione dei nomi all'importazione

Requisiti: PB-046
Baseline: ae0e930e
Stato: proposta

Scopo: mostrare artisti, album e titoli con una grafia pulita e coerente senza modificare i file, a costo trascurabile durante l'importazione.

Struttura:
- `app/src/main/java/com/poupa/vinylmusicplayer/discog/tagging/NameNormalizer.java` (previsto): regole sul singolo testo, in funzioni pure;
- `app/src/main/java/com/poupa/vinylmusicplayer/discog/tagging/NameCanonicalizer.java` (previsto): grafia già presente per artista e album, per chiave di confronto;
- `app/src/main/java/com/poupa/vinylmusicplayer/discog/Discography.java`: `addSong` applica le regole a ogni brano importato, sotto il lucchetto della cache;
- `app/src/main/java/com/poupa/vinylmusicplayer/util/PreferenceUtil.java`: interruttore `normalize_names`.

Interfacce:
- ingresso: il brano con i valori letti da MediaStore e dai tag (`TagExtractor`);
- uscita: lo stesso brano con `title`, `albumName`, `artistNames`, `albumArtistNames` normalizzati, registrato nella cache e nel database;
- configurazione: `normalize_names`, acceso di predefinito, esportabile; cambiarlo avvia una nuova sincronizzazione completa della libreria;
- precondizione: chiamata con il lucchetto della cache tenuto (come oggi `addSong`).

Dipendenze: usa `java.text.Normalizer`; è usata da `Discography.addSong`. Il resto di TrackTwo vede solo i valori normalizzati; l'editor dei tag legge i file.

Comportamento:
- **Testo (sempre, anche con l'interruttore spento).** Forma Unicode NFC, come già faceva Vinyl.
- **Pulizia (interruttore acceso).** Tolti caratteri di controllo e invisibili (`\p{Cc}` salvo nessuno, `\p{Cf}` come spazi di larghezza zero e marcatori di direzione); spazi Unicode trasformati in spazio semplice; spazi ai bordi tolti e ripetuti ridotti a uno.
- **«feat.».** Nel titolo e negli artisti le forme `ft`, `ft.`, `feat`, `feat.`, `featuring` (maiuscole comprese) seguite da uno spazio diventano `feat.`; solo come parola intera, preceduta da spazio o parentesi aperta, così «Aftermath» o «Defeat» restano intatti.
- **Artisti ospiti.** Un nome di `artistNames` della forma `A feat. B` diventa due nomi, `A` e `B`; `B` può contenere `, ` e ` & `, che lo separano ulteriormente solo dentro la parte dopo «feat.». `albumArtistNames` non si divide. Nomi ripetuti si tolgono mantenendo l'ordine.
- **Numero di traccia nel titolo.** Se il titolo comincia con il numero di traccia del brano (`trackNumber % 1000`), con o senza zeri iniziali, seguito da ` - `, `. `, `-`, `_` o spazio, e resta un testo non vuoto, il prefisso si toglie.
- **Grafia canonica.** La chiave di confronto è il testo pulito, senza accenti (NFD senza segni diacritici), in minuscolo, con apostrofi tipografici uguali a `'`. Per ogni chiave di artista resta la prima grafia vista; per il nome dell'album la chiave comprende l'identificativo dell'album di MediaStore, quindi l'unificazione avviene solo dentro lo stesso album. Le grafie si registrano anche per i brani caricati dal database all'avvio, così una nuova importazione si allinea a quelle già presenti.
- **Costo.** Lineare nel numero di brani, nessuna allocazione per brano oltre alle stringhe risultanti; mappe in memoria delle chiavi viste.

Limiti ed errori: i nomi con «&» nel campo artista restano interi (gruppi come «Simon & Garfunkel»); un nome ospite scritto senza «feat.» non viene riconosciuto. Una grafia sbagliata importata per prima diventa quella canonica finché la libreria non si risincronizza dopo la correzione del file.

Verifica: VER-007, VER-015
Decisioni: DEC-012
