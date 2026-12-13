# Verifica su emulatore locale

Dal 13/12/2026 le prove su emulatore fanno parte delle verifiche di sviluppo (DEC-024, VER-019). Le precedenti esclusioni sono superate. Il collaudo con telefono, Google Assistant e Android Auto reale resta distinto (VER-010/011).

## Preparazione

Servono JDK, SDK Android, adb, emulator e un'immagine di sistema. Se avdmanager usa una home Java diversa dalla home della shell, si dichiara ANDROID_AVD_HOME, senza modificare HOME.

```sh
$ANDROID_SDK_ROOT/cmdline-tools/latest/bin/sdkmanager 'emulator' 'system-images;android-34;default;x86_64'
printf 'no\n' | $ANDROID_SDK_ROOT/cmdline-tools/latest/bin/avdmanager create avd --name tracktwo-layout-api34 --package 'system-images;android-34;default;x86_64' --device pixel_4
```

Con KVM utilizzare l'accelerazione disponibile. Senza `/dev/kvm`, provare TCG (`-accel off`) e rendering software, documentati nelle [opzioni ufficiali](https://developer.android.com/studio/run/emulator-commandline). Le versioni recenti dell'emulatore possono richiedere ANDROID_I_WANT_MY_TCG=yes. Registrare la versione effettivamente funzionante e gli eventuali crash dello strumento, separati dai difetti dell'app.

```sh
ANDROID_AVD_HOME="$HOME"/.android/avd ANDROID_I_WANT_MY_TCG=yes $ANDROID_SDK_ROOT/emulator/emulator -avd tracktwo-layout-api34 -no-window -no-audio -no-snapshot -no-boot-anim -no-metrics -accel off -gpu swiftshader_indirect -feature -Vulkan -cores 1
```

La prima accensione software può richiedere diversi minuti. Attendere dispositivo online e `adb shell getprop sys.boot_completed` uguale a 1. Conservare log locale dell'emulatore e non attribuire un mancato boot alla build dell'app.

## Backend software alternativo

Il 13/12/2026 le prove con SwiftShader hanno causato SIGSEGV nello strumento (backtrace in libGLESv2.so), prima di avviare TrackTwo, sia con API 30 sia API 34. È stato quindi preparato il backend Mesa llvmpipe con Xvfb, senza GPU fisica:

```sh
Xvfb :99 -screen 0 1280x720x24 -nolisten tcp
ANDROID_AVD_HOME="$HOME"/.android/avd DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe <cartella-emulatore>/emulator -avd tracktwo-layout-api30 -port 5556 -no-window -no-audio -no-snapshot -no-boot-anim -accel off -gpu host -feature -Vulkan -memory 2048 -cores 1 -camera-back none -camera-front none
```

Per questa configurazione si installa `system-images;android-30;default;x86_64` e si crea l'AVD tracktwo-layout-api30 come sopra. Il tentativo con API 34 ed emulatore 36.5.11 ha invece incontrato un arresto QEMU durante il boot (esecuzione fuori RAM): non è dichiarato riuscito. L'AVD API 30 con emulatore 32.1.15 e Mesa completa il boot in circa quattro minuti senza KVM.

Il binario di prova 32.1.15 proviene dall’[archivio ufficiale Google](https://dl.google.com/android/repository/emulator-linux_x64-10696886.zip), estratto fuori dal repository. La parola host seleziona l’adattatore OpenGL; LIBGL_ALWAYS_SOFTWARE e GALLIUM_DRIVER ne impongono il rendering CPU Mesa. Log di avvio e backtrace restano locali tra le evidenze dell'intervento. Usare il percorso/versione realmente disponibili sulla macchina e attendere boot completato.

## Prova automatica dei layout

```sh
./gradlew assembleProvaDebug assembleProvaDebugAndroidTest
python3 -I script/prova-layout-emulatore.py --serial emulator-5556
```

Il runner `app/src/androidTest/java/com/poupa/vinylmusicplayer/LayoutSmokeInstrumentation.java` apre le vere attività Informazioni e impostazioni streaming, misura testo ed ellissi e cattura schermo a 360 dp con font 1.0/1.5 e in orizzontale con font 1.3. Il test APK è separato dall'app distribuita. Il primo avvio software può produrre ANR di System UI: chiudere l’avviso con Attendi, lasciare stabilizzare il sistema e ripetere le catture. Il runner registra e chiude l’avviso se presente e attende il rendering; una misura geometrica superata con schermata coperta da un dialogo non basta per l’ispezione visiva. Il rapporto registra SHA-256 APK e configurazioni; catture e log restano in dist/. È disponibile anche un percorso strumentato del servizio reale con input copiato in un file privato del solo emulatore, eliminato subito dopo la lettura; nessuna credenziale nel test APK.

## Collegamento e ascolto reali sul dispositivo di prova

Dopo il giro dei layout, senza altre strumentazioni attive sullo stesso emulatore:

```sh
python3 -I script/prova-streaming-emulatore.py --serial emulator-5556 --base-url https://server.example --credentials docs/vittraccia.secret
```

Il file di ingresso ha due righe non vuote, utente/email e password. Il comando usa solo l'account esplicitamente autorizzato per la prova: inserisce i campi reali delle impostazioni, preme verifica/salva, apre artisti → album → brani, avvia e mette in pausa, controlla Back e ricerca dopo ricreazione dell'attività, collega il media browser con UI chiusa ed esercita ricerca e azioni prepare/play/pause della sessione. Questo verifica la consegna del comando vocale al servizio; non simula il riconoscimento audio di Google. La strumentazione disconnette l'account nel finally, il file transitorio viene eliminato e i rapporti non contengono credenziali o titoli della libreria. Le catture del catalogo restano solo locali.

## Prova manuale complementare

1. `./gradlew assembleProvaDebug`, calcolare SHA-256 APK e installare con `adb -s emulator-5554 install -r app/build/outputs/apk/prova/debug/TrackTwo-1.0.0-prova-debug.apk`.
2. Completare introduzione e permessi; impostare lingua italiana. Aprire Informazioni dalla navigazione reale: titolo/motto, descrizione, elenco miglioramenti, crediti e link GitHub/PayPal. Scorrere fino ai pulsanti. Verificare anche base inglese.
3. Impostazioni → Servizi online → Collegamento a servizio di streaming online: descrizione, URL, credenziali mascherate e azioni. Nessuna credenziale nei dump/screenshot condivisi. Inserimento da file locale tramite automazione con argomenti non stampati oppure compilazione manuale; non salvare segreti negli script.
4. Sul servizio collegato: artisti → album → brani; ricerca, apertura album, Back, riproduzione, pausa, ritorno dalla UI del lettore, background e rotazione. Controllare query, lista e ancora di scorrimento. Disconnessione e cambio profilo invalidano il contesto.
5. Ripetere i layout con schermo stretto (360 dp), caratteri grandi (font_scale 1.3 e 1.5) e orientamento orizzontale. Verificare che ogni azione sia raggiungibile scorrendo e che titolo/motto non siano ellittici.
6. Salvare screenshot (`adb exec-out screencap -p`) e gerarchia (`uiautomator dump`) fuori da Git. Leggere logcat per FATAL EXCEPTION/ANR dell'app. Nei dump delle impostazioni configurate possono comparire URL/utente: tenerli locali e non allegarli.
7. Riportare versione emulatore, API Android, risoluzione/densità/font scale, nome app, variante, SHA-256 APK, azioni, esiti e difetti corretti. Riprovare dopo ogni correzione di layout. Nessuna prova del riconoscimento Google su immagine AOSP senza i servizi Google.

## Evidenze dell'intervento

Percorso locale: `dist/streaming-20261213/emulatore/`, con rapporto e catture. Il diario versionato in `docs/progetto/done.md` descrive solo prove realmente eseguite e impedimenti residui; l'esito formale legato a un commit segue il processo comune.
