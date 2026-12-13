# Deploy di TrackTwo

Procedure per portare una versione di TrackTwo sul telefono del PO e nella traccia di test interno di Google Play (processo comune §5.8, PROC-20). Aggiornato il 13/12/2026.

## Ambienti e responsabilità

| Destinazione | Che cosa | Chi esegue | Chi autorizza |
|---|---|---|---|
| Telefono del PO, variante `prova` | APK `com.smallsnap.tracktwo.prova`, installato a mano con `adb` accanto alla versione di Play (PB-008) | il PO, o lo sviluppo che gli consegna l'APK | il PO; un commit di implementazione basta, perché è un ambiente di prova |
| Google Play, traccia di test interno | bundle `com.smallsnap.tracktwo`, firmato con la chiave di caricamento del PO (PB-006) | il PO | il PO, da un commit in fase di consuntivo |

Emulatore locale di sviluppo: installazione e verifiche in [docs/emulatore.md](emulatore.md), VER-019, autorizzate dal PO il 13/12/2026 anche sul checkout in lavorazione. Non è un rilascio né un deploy su store.

Altre destinazioni escluse: niente produzione su Play (fuori perimetro), niente F-Droid.

## Deploy con CI/CD

Il flusso `.github/workflows/ci.yml` parte a ogni push e pull request e a richiesta. Esegue i test di unità (build debug di `prova`: AGP 9 li crea solo per il tipo di build dei test), costruisce `prova` (debug e release) e il bundle `play` **senza firma**, esegue il lint e conserva APK, bundle e rapporti come artefatti. **Non pubblica**: secondo DEC-006 la chiave di caricamento e le credenziali di Play non stanno su GitHub. Il deploy su Play è quindi sempre la procedura qui sotto; il flusso serve da verifica.

## Deploy senza CI/CD (emergenza)

Per TrackTwo è la procedura ordinaria del deploy su Play, perché il flusso CI non pubblica (DEC-006); la esegue e la autorizza il PO, da un commit in fase di consuntivo per Play e da qualunque commit per la variante `prova` (processo §5.8). Si prova al primo caricamento nella traccia di test interno e poi a ogni cambio della configurazione di firma o di Play Console; finché non è provata, la prova è un'attività in `docs/progetto/todo.md`.

Prerequisiti: repository al commit da consegnare, senza modifiche non registrate; JDK 17 o successivo; SDK Android con la piattaforma 37; per Play, `upload-keystore.properties` e la chiave di caricamento fuori dal repository (fase 0 del piano, punto 6).

Verifiche, le stesse del flusso, prima di ogni deploy:

```
./gradlew testProvaDebugUnitTest lintProvaDebug assembleProvaDebug assembleProvaRelease bundlePlayRelease
python3 -I script/tracciabilita.py --check
python3 -I script/verifica-repository.py tutto
```

### Variante `prova` sul telefono

1. `./gradlew assembleProvaDebug` (oppure `assembleProvaRelease` per provare la build ottimizzata da R8).
2. Copia in `dist/<versione>/` con `SHA256SUMS` (cartella esclusa da Git).
3. Telefono collegato: `adb install -r dist/<versione>/TrackTwo-1.0.0-prova-debug.apk`. Il nome della versione contiene il commit e l'ora della build.
4. In Android Auto, una app non installata da Play compare solo con «Origini sconosciute» attiva nelle impostazioni sviluppatore di Android Auto.

### Bundle `play` nella traccia di test interno

1. Il commit è in fase di consuntivo; `versionCode` in `app/build.gradle` è maggiore di quello già caricato.
2. `./gradlew bundlePlayRelease`: il bundle firmato è in `app/build/outputs/bundle/playRelease/`.
3. Play Console → TrackTwo → Test interno → Crea nuova release → carica il bundle → note di rilascio dal `CHANGELOG.md` → revisione e avvio.
4. Si annota il deploy in `docs/progetto/done.md` con il modello «Deploy» del processo, in un commit che contiene solo questa annotazione.

## Dopo il deploy

- **Telefono, `prova`:** avvio, riproduzione, fine dei brani, Android Auto con l'app chiusa (VER-010, VER-011). Log: `adb logcat -v threadtime > logcat.txt`, tag `VinylPlayback` per la riproduzione e `MusicInfo` per biografie e copertine.
- **Play, test interno:** installazione dal link di adesione, aggiornamento da una release precedente, Android Auto con «Origini sconosciute» disattivata (VER-013).
- **Recupero:**
  - `prova`: si reinstalla l'APK precedente con `adb install -r -d` (stessa firma di debug). I dati restano; nessuna operazione irreversibile.
  - Play: si sospende la release nella traccia di test interno e si carica una release correttiva con `versionCode` maggiore. Un `versionCode` già caricato non si riusa e non si torna a un `versionCode` minore: è un'operazione irreversibile.
- **Riallineamento:** ogni versione su Play viene da un commit di `main` in fase di consuntivo; se si è caricato da un altro commit, il commit si porta su `main` e si verifica prima della release successiva.

## Segreti

- **Chiave di caricamento di Play** (`*.jks`) e il file `upload-keystore.properties` con le sue password: sulla macchina del PO, fuori dal repository (`.gitignore` li esclude), con una copia di riserva e la password nel gestore di password; vi accede solo il PO. Mai nel repository, nei log o nei messaggi agli agenti (PROC-10). Persa la chiave, il supporto di Play la sostituisce (Play App Signing).
- **Chiave di debug** della macchina di build (`~/.android/debug.keystore`): firma la variante `prova`; persa, la variante si reinstalla dopo averla disinstallata (i suoi dati si perdono).
- **Credenziali di Play Console**: dell'account Google del PO; nessuna credenziale di Play su GitHub (DEC-006).
