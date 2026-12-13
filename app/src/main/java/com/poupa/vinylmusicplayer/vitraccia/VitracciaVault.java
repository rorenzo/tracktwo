// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: no SharedPreferences/export/backup contains credentials, including the configurable server URL.
import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import com.google.gson.Gson;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class VitracciaVault {
    private static final String ALIAS = "tracktwo.vitraccia.credentials.v1";
    private final AtomicFile file;
    public static final class Config {
        public String profile;
        public String server;
        public String username;
        public String password;
        public String provider;
        public Config(String server, String username, String password) {
            this.profile = UUID.randomUUID().toString();
            this.server = VitracciaClient.normalizeServer(server);
            this.username = username.trim();
            this.password = password;
            if (this.username.isEmpty() || password.isEmpty()) {throw new IllegalArgumentException("Inserisci nome utente/email e password.");}
        }
    }
    public VitracciaVault(Context context) {
        file = new AtomicFile(new File(context.getNoBackupFilesDir(), "vitraccia-v1.enc"));
    }
    private SecretKey key() throws GeneralSecurityException, IOException {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore"); store.load(null);
        if (store.containsAlias(ALIAS)) {return (SecretKey) store.getKey(ALIAS, null);}
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }
    public synchronized Config load() throws IOException {
        if (!file.getBaseFile().exists()) {return null;}
        try {
            byte[] data = file.readFully();
            if (data.length < 28 || data.length > 64 * 1024) {throw new IOException("Credenziali streaming non leggibili: configura nuovamente il collegamento.");}
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Arrays.copyOf(data, 12)));
            Config config = new Gson().fromJson(new String(cipher.doFinal(data, 12, data.length - 12), StandardCharsets.UTF_8), Config.class);
            if (config == null || config.profile == null || config.username == null || config.password == null) {throw new IOException("Configurazione streaming incompleta.");}
            UUID.fromString(config.profile);
            config.server = VitracciaClient.normalizeServer(config.server);
            if (config.provider == null) {config.provider = "vitraccia";} // Existing encrypted profiles remain usable.
            if (!config.provider.equals("vitraccia") && !config.provider.equals("subsonic")) {throw new IOException("Tipo di servizio streaming non riconosciuto.");}
            return config;
        } catch (GeneralSecurityException | RuntimeException error) {
            throw new IOException("Credenziali streaming non leggibili: configura nuovamente il collegamento.");
        }
    }
    public synchronized void save(Config config) throws IOException {
        FileOutputStream out = null;
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.ENCRYPT_MODE, key());
            byte[] encrypted = cipher.doFinal(new Gson().toJson(config).getBytes(StandardCharsets.UTF_8));
            out = file.startWrite(); out.write(cipher.getIV()); out.write(encrypted); file.finishWrite(out);
        } catch (GeneralSecurityException | IOException error) {
            if (out != null) {file.failWrite(out);}
            throw new IOException("Impossibile salvare le credenziali streaming.");
        }
    }
    public synchronized void clear() {file.delete();}
}
