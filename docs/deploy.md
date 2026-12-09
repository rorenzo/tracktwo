# Deploy di pianoB

Procedure per portare una versione di pianoB sul telefono del PO e nella traccia di test interno di Google Play (processo comune §5.8, PROC-20). Aggiornato il 09/12/2026.

## Ambienti e responsabilità

| Destinazione | Che cosa | Chi esegue | Chi autorizza |
|---|---|---|---|
| Telefono del PO, variante `prova` | APK `com.smallsnap.pianob.prova`, installato a mano con `adb` accanto alla versione di Play (PB-008) | il PO, o lo sviluppo che gli consegna l'APK | il PO; un commit di implementazione basta, perché è un ambiente di prova |
| Google Play, traccia di test interno | bundle `com.smallsnap.pianob`, firmato con la chiave di caricamento del PO (PB-006) | il PO | il PO, da un commit in fase di consuntivo |

Non ci sono altre destinazioni: niente produzione su Play (fuori perimetro), niente F-Droid.

## Deploy con CI/CD

Il flusso `.github/workflows/ci.yml` parte a ogni push e pull request e a richiesta. Esegue i test di unità (build debug di `prova`: AGP 9 li crea solo per il tipo di build dei test), costruisce `prova` (debug e release) e il bundle `play` **senza firma**, esegue il lint e conserva APK, bundle e rapporti come artefatti. **Non pubblica**: secondo DEC-006 la chiave di caricamento e le credenziali di Play non stanno su GitHub. Il deploy su Play è quindi sempre la procedura qui sotto; il flusso serve da verifica.

## Deploy senza CI/CD (procedura ordinaria)

Prerequisiti: repository al commit da consegnare, senza modifiche non registrate; JDK 17 o successivo; SDK Android con la piattaforma 37; per Play, `upload-keystore.properties` e la chiave di caricamento fuori dal repository (fase 0 del piano, punto 6).

Verifiche, le stesse del flusso, prima di ogni deploy:

```
./gradlew testProvaDebugUnitTest lintProvaDebug
```

### Variante `prova` sul telefono

1. `./gradlew assembleProvaDebug` (oppure `assembleProvaRelease` per provare la build ottimizzata da R8).
2. Copia in `dist/<versione>/` con `SHA256SUMS` (cartella esclusa da Git).
3. Telefono collegato: `adb install -r dist/<versione>/pianoB-1.0.0-prova-debug.apk`. Il nome della versione contiene il commit e l'ora della build.
4. In Android Auto, una app non installata da Play compare solo con «Origini sconosciute» attiva nelle impostazioni sviluppatore di Android Auto.

### Bundle `play` nella traccia di test interno

1. Il commit è in fase di consuntivo; `versionCode` in `app/build.gradle` è maggiore di quello già caricato.
2. `./gradlew bundlePlayRelease`: il bundle firmato è in `app/build/outputs/bundle/playRelease/`.
3. Play Console → pianoB → Test interno → Crea nuova release → carica il bundle → note di rilascio dal `CHANGELOG.md` → revisione e avvio.
4. Si annota il deploy in `done.md` (modello «Deploy» del processo), quando il progetto avrà adottato i suoi registri (fase 0).

## Dopo il deploy

- **Telefono, `prova`:** avvio, riproduzione, fine dei brani, Android Auto con l'app chiusa (VER-010, VER-011). Log: `adb logcat -v threadtime > logcat.txt`, tag `VinylPlayback` per la riproduzione e `MusicInfo` per biografie e copertine.
- **Play, test interno:** installazione dal link di adesione, aggiornamento da una release precedente, Android Auto con «Origini sconosciute» disattivata (VER-013).
- **Recupero:**
  - `prova`: si reinstalla l'APK precedente con `adb install -r -d` (stessa firma di debug). I dati restano; nessuna operazione irreversibile.
  - Play: si sospende la release nella traccia di test interno e si carica una release correttiva con `versionCode` maggiore. Un `versionCode` già caricato non si riusa e non si torna a un `versionCode` minore: è un'operazione irreversibile.
- **Segreti:** chiave di caricamento e password restano sulla macchina del PO, mai nel repository, nei log o nei messaggi agli agenti (PROC-10). Persa la chiave, il supporto di Play la sostituisce (Play App Signing).
