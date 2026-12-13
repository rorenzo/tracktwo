# Specifica dell'interfaccia IF-10 · Avvisi di riproduzione alle altre app

Versione: 1.0.0
Baseline: 20bdc58f
Stato: recuperata il 12/12/2026

Operazioni o messaggi: broadcast «sticky» inviati da `MusicService.sendPublicIntent` a ogni cambio: `com.android.music.metachanged` (brano cambiato), `com.android.music.playstatechanged` (riproduzione avviata o fermata), `com.android.music.queuechanged` (coda cambiata). Le azioni interne `com.poupa.vinylmusicplayer.*` restano dentro l'app (PB-013) e non fanno parte di questa interfaccia. Nessuna risposta attesa.
Dati: extra `id` (long), `artist` (artisti separati da «; »), `album`, `track` (titolo), `duration` e `position` (millisecondi, long), `playing` (boolean), `scrobbling_source` (`com.poupa.vinylmusicplayer`, valore storico tenuto per compatibilità con gli scrobbler).
Trasporto: broadcast di Android senza destinatario esplicito, convenzione del lettore musicale di AOSP usata dagli scrobbler.
Sequenze e stati: un avviso a ogni cambio, nell'ordine in cui avvengono; il valore sticky dà l'ultimo stato a chi si registra dopo.
Concorrenza, tempi e limiti: inviati dal thread del servizio; nessun limite di frequenza oltre ai cambi reali.
Sicurezza: i dati sono pubblici per scelta (sono quelli mostrati dalla notifica); nessun dato dell'utente oltre al brano corrente.
Versioni e compatibilità: i nomi delle azioni e degli extra non cambiano, perché altre app li leggono; togliere un extra aumenta la versione maggiore.
Verifica: VER-008
