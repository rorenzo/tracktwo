# Verifiche locali del 13/12/2026: streaming e interfaccia

Nota di sviluppo sul checkout in lavorazione, senza credenziali o dati del catalogo. Non è un rilascio né un consuntivo del processo: l'identità autore Git non è configurata e manca il commit di implementazione cui associare il rapporto formale. Gli stati PB-052…PB-058 restano parziali per questo motivo; i campi Ultimo esito delle procedure attendono il rapporto del processo, non significano che le prove qui elencate siano state saltate.

Intervento: PB-052…PB-058, SPEC-VIT-01, SPEC-UI-03, IF-01/14/15, DEC-021…DEC-024. [Procedure](test.md), [specifica streaming](specifiche/vitraccia.md), [specifica UI](specifiche/interfaccia.md), [riproduzione delle prove su emulatore](../emulatore.md).

## Prove di sviluppo

| Controllo | Risultato locale |
|---|---|
| Test Java | 149 superati, nessun errore o salto; 16 Vi-Traccia e 22 nuovi test Subsonic/stato/voce |
| Test Python della tracciabilità | 30 superati |
| Collegamenti di requisiti, specifiche, codice, decisioni e verifiche | Superato; il controllo statico non apre il contratto riservato, che viene confrontato dal test locale Java |
| Contratto Subsonic IF-15 | OpenAPI 3.0.3 valido; chiamate effettive dei nove endpoint confrontate con il contratto |
| Nome visibile | TrackTwo, verificato anche nel manifest compilato dell'APK; variante/appId/firma di prova conservati |
| Lint | Nessun nuovo errore rispetto alla baseline; 10 avvisi, fra cui risorse preesistenti divenute inutilizzate |
| Build | Debug e release prova, bundle Play e APK di strumentazione costruiti; APK di strumentazione separato dal prodotto |
| Segreti | Esclusioni Git verificate; controllo sull'indice temporaneo superato, password effettiva assente da sorgenti non ignorati e contenuti decompressi degli APK. L'indirizzo PayPal è pubblico per richiesta esplicita del PO |
| Verifica generale dipendenze | Restano i due rilievi preesistenti su JitPack e fork VinylMusicPlayer, separati da questo intervento |

## Layout sull'emulatore reale

Ambiente riuscito: Android 11/API 30 x86_64, Android Emulator 32.1.15, senza accelerazione hardware, rendering OpenGL su CPU ([procedura](../emulatore.md)). I tentativi con SwiftShader hanno fatto terminare lo strumento; l'emulatore 36.5.11 con API 34 si è fermato durante il boot. Questi tentativi non sono prove riuscite dell'app.

| Configurazione | Risoluzione, densità | Font | Esito |
|---|---|---|---|
| Verticale stretto | 720×1280 px, 320 dpi (360 dp) | 1.0 | Superato |
| Verticale con caratteri grandi | 720×1280 px, 320 dpi | 1.5 | Superato |
| Orizzontale | 1280×720 px, 320 dpi | 1.3 | Superato |

Il runner apre le vere attività, misura layout/ellissi di titolo, motto, descrizione e azioni, verifica il contrasto dei sei pulsanti Informazioni (almeno 4.5) e acquisisce le schermate. Ispezione visiva delle catture, senza sovrapposizioni di sistema; nessuna FATAL EXCEPTION dell'app nei tre giri.

L'ispezione ha trovato e corretto il titolo lungo delle impostazioni troncato (ora multilinea e altezza adattiva) e il testo/icone dei MaterialButton troppo chiari nel tema chiaro (ora colori del tema espliciti). Il primo boot software ha mostrato anche un ANR di System UI: le prime catture coperte dal dialogo sono state ripetute dopo Attendi e non costituiscono l'ispezione visiva finale. Questa prova non misura la fluidità o le prestazioni di un telefono reale.

Evidenze locali, escluse da Git: `dist/streaming-20261213/emulatore/contrasto/rapporto-layout.json`, sottocartelle portrait, large-font, landscape con screenshot e risultato strumentato. Il rapporto riporta l'impronta dell'APK effettivamente provato; le successive modifiche ai soli comandi del servizio vengono verificate separatamente.

## Istanza e limiti esterni

La nuova prova Vi-Traccia supera login, catalogo, ricerca, 401 senza bearer, rinnovo con rotazione e logout. Audio con due Range 206 e copertine 200 per tre album: superato il precedente impedimento 502 registrato nel diario. Il PO conferma l'ascolto sul telefono.

Il gateway Subsonic della stessa istanza restituisce codice 41 per token; p=enc: raggiunge il gateway ma torna codice 0 da Navidrome senza dati. Il client implementa il recupero consentito dal protocollo e rifiuta il collegamento fallito; nessuna prova positiva su quel gateway dichiarata. La compatibilità Subsonic è verificata con HTTP reale su server controllato, compresi audio e cache, non con un account inventato.

La strumentazione aggiuntiva sul servizio reale è superata: compilazione dei campi e verifica/salvataggio cifrato, catalogo gerarchico, avvio dell'audio e pausa, Back al contesto, ricerca conservata dopo ricreazione, browser del fornitore e ricerca con UI chiusa, prepareFromSearch senza avviare audio e playFromSearch/pause tramite MediaController. Nessun crash dell'app. L'emulatore è avviato senza uscita audio: vengono verificati decodifica/stato del lettore e comandi, mentre l'ascolto udibile è confermato dal PO sul telefono.

Rapporto: `dist/streaming-20261213/emulatore/streaming-stato/rapporto-streaming.json`, esito PASS e impronta APK `18f103aa92219058b39406090ba857234010a5a5ae9d80ee756740e04c22d565`; passaggi in instrumentation.txt e catture locali del catalogo. Riproduzione con `script/prova-streaming-emulatore.py`. I primi due tentativi del test avevano presupposti errati (metadati subito disponibili alla nuova connessione e notifica della coda della sessione, che l'app non pubblica): corretti per osservare stato e metadati effettivi della preparazione. I rapporti falliti restano locali e non sono riportati come prove vocali superate. Il riconoscimento audio della frase da Google, il client Android Auto reale e il caricamento da Play restano i collaudi VER-011 e VER-013. Nessuna donazione, pubblicazione GitHub o transazione PayPal è stata eseguita.
