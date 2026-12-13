# Lavoro da fare

Attività aperte (processo comune §5.7). Lo stato dei requisiti sta in [requisiti.md](requisiti.md).

## Streaming online, Android Auto e interfaccia Informazioni (13/12/2026)

Richiesta del PO, testuale:

> ora funziona anche l'ascolto.
> facciamo delle modifiche:
> nelle impostazioni, nei servizi online non mettiamo "collegamento a vitraccia", ma collegamento a servizio di streaming online.
> una volta aperto resta la descrizione, url e credenziali, e pulsanti azione.
> implementiamo anche api subsonic.
> faciamo probe su accesso se risponde vitraccia il servizio è vitraccia altrimenti subsonic.
> di conseguenza vengono customizzate le label nel menù ascolto.
> per vitraccia la navigazione tra album, artisti brani etc è caotica, non c'è una gerarchia e "back" ti fa tornare all'inizo, non al punto in cui eri.
> nelle info aggiungiamo l'icona buy me a beer legata a paypal [indirizzo del PO]
> a rorenzo, come sviluppatore manca l'icona github,
> lil nome e il motto dell'app sono tagliati
> non c'è un elenco degli improvement rispetto a vinyl,
> la descrizione tracktwo è..... è troppo brutta da vedere.
> fixa end to end.
> poi togli prova dal nome app

Ulteriore richiesta del PO:

> servizi esternei devono essere usabili anche in androidauto.
> implementiamo integrazione con assistente vocale di androidauto anche sia per servizi esterni di streamiong che per la libreria locale "ehi google riproduci u2 su track2"

Ulteriori richieste del PO:

> buy me a beer anche in github/readme
>
> testala anche su emulatore locale per vedere layout. elimina l'esclusione dei test su emulatore dalla documentazione. tieni aghgiornata tutta la documentazione su modifiche, decisioni e requisiti etc

- [x] Navigazione, ricerca e azioni della sessione per entrambe le sorgenti · PB-058 · test controllati e prova reale del media browser/sessione su emulatore superati; riconoscimento Google e host Auto reale restano nel collaudo aperto sotto.
- [x] Riconoscimento automatico e client Subsonic, impostazioni generiche e label del fornitore · PB-055 · codice e test controllati presenti; prova positiva sul gateway del PO ancora aperta sotto.
- [x] Gerarchia della libreria con cronologia di navigazione, ricerca e posizione ripristinate da Back · PB-056 · prove di stato e build superate; rendering e percorso reale in VER-019.
- [x] Informazioni leggibili, miglioramenti, GitHub di rorenzo, sostegno via PayPal anche in README/GitHub e nome TrackTwo senza «prova» · PB-057, PB-002, PB-008 · layout strumentati e ispezionati su emulatore in tre configurazioni, contrasto corretto, build e link verificati; nessuna transazione eseguita.

## Integrazione Vi-Traccia: streaming e ricerca (12–13/12/2026)

Richiesta del PO, testuale:

> lavoriamo in pianoB
> escudi da git vitraccia.secret e openapi.json (quello nella root del progetto)
>
> vitraccia è un progetto di un amico. vorrei integrare in track2 l'accesso alla libreria che espone tramite api.
> le credenziali di accesso sono quelle in vitraccia.secret.
> url e credenziali devono essere imposatbili dall'ux delle impostazioni.
>
> controlla se in openaspi.json abbiamo tutte le informazioni necessarie altrimenti dimmi che manca

Precisazione del PO: «track2 è in nuovo nome di pianob». Il prodotto è TrackTwo (DEC-020); il checkout si chiama ancora pianoB.

**Analisi iniziale del 12/12, prima dell'accesso all'istanza.** Il contratto locale è OpenAPI 3.1.0, versione del fornitore 0.1.0: validazione formale superata, 103 schemi, 305 riferimenti interni tutti risolti. Descrive login con nome utente e password in un form, access token bearer, refresh token facoltativo, dati dell'utente, artisti, album, brani, ricerca, copertine e testi. È una base per progettare il client, ma non basta a chiudere l'integrazione dell'audio e della sessione senza chiarimenti o prove sul servizio.

**Materiale locale.** Al momento della richiesta i file sono `docs/openapi.json` e `docs/vittraccia.secret`, entrambi mai versionati nella storia locale esaminata. `.gitignore` esclude questi percorsi, le due grafie del nome del segreto in `docs/` e nella root, e `openapi.json` nella root. Non copiare le credenziali nei sorgenti, nei documenti, nei log o nei pacchetti.

**Lacune del documento iniziale (esiti successivi sotto):**

1. URL base dell'istanza, compreso un eventuale prefisso: manca `servers` nel contratto e il file delle credenziali non contiene URL. Senza di esso non è stata fatta alcuna prova di login o della libreria reale.
2. Famiglia di API destinata ai client esterni: il documento espone catalogo musicale, ascolto tramite Navidrome e libreria del laboratorio. Gli identificativi dei brani del catalogo sono stringhe, quelli del laboratorio interi; non sono intercambiabili. Il catalogo musicale ha navigazione per artisti e album e paginazione esplicita, ma manca una descrizione della relazione fra le tre superfici e dei permessi applicati.
3. Contratto dei contenuti binari: streaming, download e copertine sono descritti come risposte JSON con schema vuoto. Servono MIME effettivi, intestazioni, eventuali redirect, mantenimento dell'autenticazione, supporto a `Range` e risposte `206`/`416` per avanzamento nel brano e ripresa, formati audio ed eventuale transcodifica. Il testo menziona Navidrome, ma non specifica questi comportamenti.
4. Sessione: durata e scadenza dei token, modalità per il client Android quando il refresh token è assente, eventuale uso di cookie, rotazione e revoca al rinnovo o al logout. Confermare se il campo `username` del login accetta l'email presente nelle credenziali.
5. Errori e autorizzazioni: mancano risposte documentate per autenticazione scaduta, accesso negato, contenuto non disponibile, limitazione delle richieste ed errore del servizio a valle. I flag di accesso a libreria, playlist e download ci sono nei dati utente, ma non ne è precisato l'effetto sulle singole operazioni; mancano anche limiti di frequenza e concorrenza.
6. Se si sceglie il gateway Subsonic, servono versione supportata, autenticazione, parametri, operazioni ed errori: le route generiche presenti nel file non costituiscono da sole il contratto del gateway.

**Integrazioni testuali del PO:**

> streaming con accesso predittivo (scarica in cache la successiva)
>
> prova a ricavale quello che manca accedendo.
> poi implementa la funzione nedn to end
>
> ovviamente anche la ricerca

Il PO ha comunicato URL dell'istanza e documentazione; il servizio espone OpenAPI da `/api/openapi.json`. DEC-021 registra il perimetro scelto. Implementazione in SPEC-VIT-01, requisiti PB-052…PB-054.

**Stato corrente al 13/12/2026.** Implementati impostazioni con archivio cifrato senza backup, verifica di accesso e catalogo prima del salvataggio, disconnessione, catalogo paginato, ricerca e dettaglio degli album/artisti, streaming nella coda esistente, buffering asincrono, cache privata limitata e precaricamento cancellabile del successivo effettivo. Il salvataggio della coda conserva i riferimenti remoti senza credenziali; i menu dei file locali sono esclusi sui remoti. La cache si può svuotare ed è rimossa al cambio del collegamento.

**Prove iniziali dell'istanza (storico, superate dalla nuova verifica sotto).** Login con l'email fornita riuscito; bearer senza cookie sufficiente alle letture, token con scadenza osservata a circa un'ora, refresh JSON con rotazione e logout riusciti. Catalogo, dettaglio, ricerca e rifiuto 401 senza bearer verificati. Audio e copertine restituiscono 502 su tre album diversi; anche l'alternativa listening fallisce. Formati reali, Range e seek sull'istanza restano non provati: il client li tratta con prove controllate e non presume che il backend li supporti. Il download permanente non fa parte dell'intervento. I risultati live senza credenziali sono sotto dist/, esclusi da Git.

**Attività residue:**

- [ ] Ripetere la verifica quando il servizio restituisce audio e copertine, poi collaudare sul telefono e in auto · per VER-017 · chiusa quando: ascolto reale, Pausa durante buffering, seek, coda e cache risultano provati.
- [x] Registrare i commit e il rapporto di consuntivo dopo la configurazione dell'identità dell'autore Git, attualmente assente · per PB-052, PB-053, PB-054 · chiusa quando: le evidenze hanno un commit verificato.
- [x] Revisione indipendente del nuovo collegamento e dei cambi al lettore · per PB-052, PB-054 · chiusa quando: i rilievi sono registrati e risolti o motivati (PROC-11).

## Intervento in corso: stato dell'arte, servizi aperti, normalizzazione, processo (12/12/2026)

Richiesta del PO del 12/12/2026, testuale:

> implementiamo end to end
> aggiorniamo allo stato dell'arte, abbandoniamo le librerie deprecate/abbandonate e sostituiamole con le attuali
> Gradle è alla 9.9.3, è uscita la 9.9.4;
> OkHttp arriva come dipendenza di Retrofit alla 4.12.0, mentre l'ultima è la 5.5.1.
> 11 librerie abbandonate (DEC-009). Fra queste material-dialogs 0.9.6, app-theme-helper, SlidingUpPanel, advrecyclerview e jaudiotagger, che arriva da JitPack. Compilano, ma ci obbligano a tenere Jetifier, che AGP 9 ha deprecato.
>
> aggiungiamo un servizio di recupero testi online open. e recupero copertine mancanti e informazioni sul brano
> normalizziamo i dati degli artisti, album e titoli all'importazione della libreria nei tag se non richiede troppo lavoro e appesantimento dell'app.
> se possiamo sostituire deezer con servizio open meglio.
> inseriamo un interruttore separato per ogni servizio
>
> creaiamo la struttura dei documenti progettuali come prescritto in processo/rocesso.md
> fixiamo la richiesta dei permessi.
>
> il passaggio media3 conviene? serve?

e, nello stesso giorno: «repo creato e cartella inizializzata. è repo pubblico. resta un progetto open sorce aggiungi/correggi anche readme. gitignore e licenza. cita vinyl come fork, ma spiega che sta evolvendo»; «poi prepara un md con i testi da inserire nelle schede di crezione in playconsolle e gli screenshots da caricare,. fuori git».

- [x] Gradle 9.9.4 e OkHttp 5.5.1 con Okio allineato · per PB-047 · chiusa quando: VER-009 con la rete non trova versioni più recenti
- [x] Sostituire le librerie abbandonate secondo DEC-015 e spegnere Jetifier · per PB-048 · chiusa quando: VER-009 senza rete passa e VER-001 passa
- [x] Richiesta dei permessi: audio necessario, notifiche facoltative, niente `READ_MEDIA_IMAGES` · per PB-016 · chiusa quando: il manifesto non ha `READ_MEDIA_IMAGES` e VER-001 passa
- [x] Copertine nella cartella con l'accesso concesso alla cartella della musica · per PB-049 · chiusa quando: l'impostazione esiste e VER-001 passa
- [x] Interruttori dei servizi online · per PB-041 · chiusa quando: la pagina «Servizi online» esiste e i test di VER-006 sugli interruttori passano
- [x] Immagini degli artisti da Wikimedia Commons e Deezer tolto · per PB-045 · chiusa quando: nessun riferimento a Deezer nel codice e IF-07 ritirata
- [x] Copertine mancanti dal Cover Art Archive · per PB-043 · chiusa quando: VER-006 passa
- [x] Testi da LRCLIB · per PB-042 · chiusa quando: VER-006 passa
- [x] Informazioni sul brano da MusicBrainz · per PB-044 · chiusa quando: VER-006 passa
- [x] Normalizzazione all'importazione: `app/src/main/java/com/poupa/vinylmusicplayer/discog/tagging/NameNormalizer.java` (previsto), `app/src/main/java/com/poupa/vinylmusicplayer/discog/tagging/NameCanonicalizer.java` (previsto), test in `app/src/test/java/com/poupa/vinylmusicplayer/discog/tagging/` (previsto) · per PB-046 · chiusa quando: VER-007 passa
- [x] Interruttori e modelli dei servizi: `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/OnlineServices.java` (previsto), `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/model/LrclibModels.java` (previsto), `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/model/CommonsModels.java` (previsto) · per PB-041 · chiusa quando: SPEC-INFO-01 non ha più percorsi previsti
- [x] Test dei contratti delle API: `app/src/test/java/com/poupa/vinylmusicplayer/musicinfo/ApiContractTest.java` (previsto) · per PB-030 · chiusa quando: VER-005 passa
- [x] README per il repository pubblico, `.gitignore`, licenza, informativa sulla privacy di TrackTwo · per PB-050 · chiusa quando: VER-002 e VER-003 passano
- [x] Testi e immagini per la scheda di Play Console, fuori da Git (`dist/play-console/`) · per PB-006 · chiusa quando: il file è consegnato al PO
- [x] Revisione indipendente dell'intervento (PROC-11) · per PB-016, PB-042, PB-043, PB-044, PB-045, PB-046, PB-048 · chiusa quando: i rilievi sono accolti o respinti con il motivo
- [x] Consuntivo con il rapporto · per VER-001…VER-009 · chiusa quando: il controllo passa in fase di consuntivo

## Specifiche da scrivere

- [ ] Scrivere la specifica recuperata dell'avvio e della fine dei brani · per CSCI-SERVIZIO «avvio e fine dei brani» · chiusa quando: la matrice cita la sua SPEC-…
- [ ] Scrivere la specifica recuperata delle barre di sistema · per CSCI-UI «tutto schermo» · chiusa quando: la matrice cita la sua SPEC-…

## Difetti noti

- [ ] Corse fra la fine di un brano e una pausa o un salto nello stesso istante (revisione di Codex del 07/12/2026, R1): un'identità degli eventi di fine brano · per PB-021 · chiusa quando: un test di unità riproduce la corsa e passa
- [ ] Il servizio entra in primo piano solo dopo il ripristino della coda (ANR sull'emulatore del 13/12/2026, codice di Vinyl): avviato con `startForegroundService()`, `MusicService` chiama `startForeground()` da `updateNotification()`, che arriva quando il thread QueueSaveHandler ha finito `restoreQueuesAndPosition()` → `openCurrent()` → `MediaPlayer.prepare()` tenendo il lock del servizio; se la preparazione supera il limite di Android (10 s) l'app va in ANR, e da Android 12 termina (`ForegroundServiceDidNotStartInTimeException`), per esempio all'avvio da Android Auto con l'app chiusa. Tolto il lock superfluo in `MediaStoreObserver.onChange` che bloccava anche `onCreate`; resta da mettere il servizio in primo piano subito (notifica minima, come `ensureForegroundForAudioFocus` da Android 15) e da preparare fuori dal lock · per PB-012 · chiusa quando: un avvio con preparazione lenta simulata non produce ANR e la prova in auto (VER-011) lo conferma
- [ ] Scrittura dei tag senza ripristino (revisione del 13/12/2026, limite noto): quando il tag nuovo non entra nello spazio del vecchio, TagLib sposta il resto del file nello stesso file, senza file temporaneo e senza segnalare errori di scrittura; disco pieno, app chiusa o scheda SD tolta durante il salvataggio possono danneggiare l'audio. La strada di jaudiotagger riscriveva l'intero file a ogni salvataggio. Possibili rimedi da provare su un telefono: controllo dello spazio libero sul descrittore prima di salvare, copia di riserva nella cache dell'app ripristinata se il controllo dopo il salvataggio fallisce · per PB-048 · chiusa quando: un salvataggio interrotto su un telefono non lascia un file danneggiato
- [ ] Coda e playlist, limiti residui dopo la revisione del 13/12/2026: «Rimuovi dalla coda» dal menu del brano toglie ancora per posizione (stessa corsa, già in Vinyl); un trascinamento annullato lascia il brano dove è stato portato (advrecyclerview lo rimetteva a posto); se la lista è sostituita durante un trascinamento, gli spostamenti fatti prima si perdono; Annulla dopo la sostituzione della coda rimette il brano nella coda nuova · per PB-048 · chiusa quando: i casi sono corretti o accettati dal PO dopo la prova sul telefono

## In attesa del PO

- [ ] In attesa del PO: passaggio a Media3 → DEC-016
- [x] Da decidere col PO: indirizzo e-mail nel link PayPal (README, FUNDING, Informazioni) e negli autori dei commit, percorsi della postazione in quattro commit vecchi: sostituire il link con uno che non mostri l'indirizzo e, se voluto, ripulire la storia con un altro push forzato · per PB-050 · chiusa quando: il PO ha deciso e la scelta è applicata → DEC-027
- [ ] Push forzato di `main` con la storia riscritta (DEC-025) · chi: PO · chiusa quando: GitHub mostra la storia nuova e fra i contributori il solo PO (l'elenco si aggiorna con qualche ritardo)
- [ ] In attesa del PO: dati da migrare da Vinyl DEBUG → DEC-005
- [x] Da confermare col PO: due album dello stesso artista con nomi diversi solo per spazi o caratteri invisibili diventano uno (la libreria d'origine riunisce gli album con lo stesso nome; PB-046 dice che la normalizzazione non riunisce album diversi) · per PB-046 · chiusa quando: il PO accetta il comportamento e il requisito lo dice, oppure il raggruppamento usa il nome del file → DEC-026, comportamento tenuto
- [ ] In attesa del PO: modo di pubblicazione su Play → DEC-006
- [ ] Il PO crea l'app nella Play Console, abilita Play App Signing, crea l'elenco dei tester e aggiunge il fattore di forma Android Auto · per PB-006, PB-007 · chiusa quando: l'app esiste nella console
- [ ] Il PO genera la chiave di caricamento fuori dal repository · per PB-006 · chiusa quando: `bundlePlayRelease` produce un bundle firmato

## Collaudo e rilascio

- [ ] Prova sul telefono · per VER-010 · chiusa quando: c'è il rapporto del PO
- [ ] Prova in auto · per VER-011 · chiusa quando: c'è il rapporto del PO
- [ ] Prova della migrazione · per VER-012 · chiusa quando: c'è il rapporto del PO
- [ ] Prova dei servizi online · per VER-014 · chiusa quando: c'è il rapporto del PO
- [ ] Prova della normalizzazione · per VER-015 · chiusa quando: c'è il rapporto del PO
- [ ] Pubblicazione nel test interno · per VER-013 · chiusa quando: c'è il rapporto del PO
- [ ] Provare la procedura di deploy senza CI/CD sulla traccia di test interno (processo §5.8) · per PB-006 · chiusa quando: il primo deploy è annotato in `done.md`

## Aggiornamento del 13/12/2026 · prove e attività residue

- [x] Togliere da test.md la frase introduttiva che dice che i campi «Ultimo esito» attendono il rapporto formale: ora c'è RAP-20261213-1 · per VER-001 · chiusa quando: la frase rimanda ai rapporti in `evidenze/`

La nuova prova `dist/streaming-20261213/vitraccia-live.json` supera login, catalogo, ricerca, 401 senza bearer, rinnovo con rotazione e logout; audio con due Range 206 e copertine 200 per tre album. Supera il precedente impedimento 502, senza riscrivere il diario storico. Il PO conferma che l'ascolto funziona.

Il gateway Subsonic della stessa istanza rifiuta i token con codice 41; il tentativo compatibile `p=enc:` raggiunge il gateway ma ottiene codice 0 («Navidrome ha risposto con un messaggio invece dei dati»). Il client gestisce entrambi gli errori senza salvare un nuovo collegamento. Il protocollo Subsonic si verifica anche con un server controllato; l'accesso positivo al gateway del PO resta una verifica esterna aperta, distinta dal funzionamento Vi-Traccia.

- [ ] Collaudo vocale con Google/Android Auto reale e app del telefono chiusa · PB-058, VER-011 · include «riproduci U2 su TrackTwo», pausa durante la ricerca e una seconda selezione che supera la prima.
- [ ] Riprovare il gateway Subsonic quando l'istanza eroga il catalogo con l'account fornito · PB-055, VER-017.
- [x] Registrare commit di implementazione e consuntivo quando disponibile l'identità autore Git; nessun push dello sviluppo.
