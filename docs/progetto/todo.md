# Lavoro da fare

Attività aperte (processo comune §5.7). Lo stato dei requisiti sta in [requisiti.md](requisiti.md).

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

- [ ] Gradle 9.9.4 e OkHttp 5.5.1 con Okio allineato · per PB-047 · chiusa quando: VER-009 con la rete non trova versioni più recenti
- [ ] Sostituire le librerie abbandonate secondo DEC-015 e spegnere Jetifier · per PB-048 · chiusa quando: VER-009 senza rete passa e VER-001 passa
- [ ] Richiesta dei permessi: audio necessario, notifiche facoltative, niente `READ_MEDIA_IMAGES` · per PB-016 · chiusa quando: il manifesto non ha `READ_MEDIA_IMAGES` e VER-001 passa
- [ ] Copertine nella cartella con l'accesso concesso alla cartella della musica · per PB-049 · chiusa quando: l'impostazione esiste e VER-001 passa
- [ ] Interruttori dei servizi online · per PB-041 · chiusa quando: la pagina «Servizi online» esiste e i test di VER-006 sugli interruttori passano
- [ ] Immagini degli artisti da Wikimedia Commons e Deezer tolto · per PB-045 · chiusa quando: nessun riferimento a Deezer nel codice e IF-07 ritirata
- [ ] Copertine mancanti dal Cover Art Archive · per PB-043 · chiusa quando: VER-006 passa
- [ ] Testi da LRCLIB · per PB-042 · chiusa quando: VER-006 passa
- [ ] Informazioni sul brano da MusicBrainz · per PB-044 · chiusa quando: VER-006 passa
- [ ] Normalizzazione all'importazione: `app/src/main/java/com/poupa/vinylmusicplayer/discog/tagging/NameNormalizer.java` (previsto), `app/src/main/java/com/poupa/vinylmusicplayer/discog/tagging/NameCanonicalizer.java` (previsto), test in `app/src/test/java/com/poupa/vinylmusicplayer/discog/tagging/` (previsto) · per PB-046 · chiusa quando: VER-007 passa
- [ ] Interruttori e modelli dei servizi: `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/OnlineServices.java` (previsto), `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/model/LrclibModels.java` (previsto), `app/src/main/java/com/poupa/vinylmusicplayer/musicinfo/model/CommonsModels.java` (previsto) · per PB-041 · chiusa quando: SPEC-INFO-01 non ha più percorsi previsti
- [ ] Test dei contratti delle API: `app/src/test/java/com/poupa/vinylmusicplayer/musicinfo/ApiContractTest.java` (previsto) · per PB-030 · chiusa quando: VER-005 passa
- [ ] README per il repository pubblico, `.gitignore`, licenza, informativa sulla privacy di TrackTwo · per PB-050 · chiusa quando: VER-002 e VER-003 passano
- [ ] Testi e immagini per la scheda di Play Console, fuori da Git (`dist/play-console/`) · per PB-006 · chiusa quando: il file è consegnato al PO
- [ ] Revisione indipendente dell'intervento (PROC-11) · per PB-016, PB-042, PB-043, PB-044, PB-045, PB-046, PB-048 · chiusa quando: i rilievi sono accolti o respinti con il motivo
- [ ] Consuntivo con il rapporto · per VER-001…VER-009 · chiusa quando: il controllo passa in fase di consuntivo

## Specifiche da scrivere

- [ ] Scrivere la specifica recuperata dell'avvio e della fine dei brani · per CSCI-SERVIZIO «avvio e fine dei brani» · chiusa quando: la matrice cita la sua SPEC-…
- [ ] Scrivere la specifica recuperata delle barre di sistema · per CSCI-UI «tutto schermo» · chiusa quando: la matrice cita la sua SPEC-…

## Difetti noti

- [ ] Corse fra la fine di un brano e una pausa o un salto nello stesso istante (revisione di Codex del 07/12/2026, R1): un'identità degli eventi di fine brano · per PB-021 · chiusa quando: un test di unità riproduce la corsa e passa

## In attesa del PO

- [ ] In attesa del PO: passaggio a Media3 → DEC-016
- [ ] In attesa del PO: dati da migrare da Vinyl DEBUG → DEC-005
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
