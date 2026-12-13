// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: the only Android owner of the current account, cache and background prediction.
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.util.InternalBroadcast;
import com.poupa.vinylmusicplayer.util.SafeToast;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import okhttp3.Response;

public final class VitracciaManager {
    public static final String CONFIG_CHANGED = "com.poupa.vinylmusicplayer.vitraccia.CONFIG_CHANGED";
    private static VitracciaManager instance;
    private final Context context;
    private final VitracciaVault vault;
    private final ExecutorService images = Executors.newFixedThreadPool(2);
    private Session session;
    public static final class Session {
        public final String profile;
        public final StreamingClient client;
        public final StreamingProvider provider;
        public final VitracciaAudioCache cache;
        volatile boolean closed;
        Session(VitracciaVault.Config config, File directory) throws IOException {
            profile = config.profile;
            provider = StreamingProvider.saved(config.provider);
            client = provider.client(config.server, config.username, config.password);
            cache = new VitracciaAudioCache(directory, VitracciaAudioCache.DEFAULT_QUOTA, client);
        }
        void close() {closed = true; cache.close(); client.close();}
    }
    private VitracciaManager(Context context) {this.context = context.getApplicationContext(); vault = new VitracciaVault(this.context);}
    public static synchronized VitracciaManager get(Context context) {
        if (instance == null) {instance = new VitracciaManager(context);}
        return instance;
    }
    public VitracciaVault.Config config() throws IOException {return vault.load();}
    public synchronized Session session() throws IOException {
        if (session == null) {
            VitracciaVault.Config config = vault.load();
            if (config == null) {throw new IOException("Configura il servizio di streaming in Impostazioni › Servizi online.");}
            session = new Session(config, new File(context.getCacheDir(), "vitraccia/" + config.profile));
        }
        return session;
    }
    public synchronized Session forReference(String reference) throws IOException {
        Session active = session();
        if (!active.profile.equals(VitracciaSong.profile(reference)) || active.closed) {throw new IOException("Il brano appartiene a un collegamento streaming precedente.");}
        return active;
    }
    public synchronized void save(VitracciaVault.Config config) throws IOException {
        try {
            VitracciaVault.Config previous = vault.load();
            if (previous != null && previous.server.equals(config.server) && previous.username.equals(config.username)
                    && previous.password.equals(config.password) && previous.provider.equals(config.provider)) {
                config.profile = previous.profile; vault.save(config); return;
            }
        } catch (IOException previousUnreadable) { /* A verified replacement may repair an unreadable old profile. */ }
        vault.save(config);
        reset();
        InternalBroadcast.send(context, CONFIG_CHANGED);
    }
    public void disconnect() {
        Session previous;
        synchronized (this) {previous = session; vault.clear(); reset();}
        InternalBroadcast.send(context, CONFIG_CHANGED);
        // Local disconnection is immediate even when the server cannot be reached for revocation.
        if (previous != null) {images.execute(() -> {try {previous.client.logout();} catch (IOException ignored) {}});}
    }
    private void reset() {
        if (session != null) {session.close(); session = null;}
        deleteCache(new File(context.getCacheDir(), "vitraccia"));
    }
    private static void deleteCache(File file) {
        File[] children = file.listFiles();
        if (children != null) {for (File child : children) {deleteCache(child);}}
        if (file.exists()) {file.delete();}
    }
    public void predict(Song song) {
        try {
            if (song != null && VitracciaSong.isRemote(song)) {forReference(song.data).cache.predict(song.data);}
            else {synchronized (this) {if (session != null) {session.cache.predict(null);}}}
        } catch (IOException ignored) { /* A missing account does not stop local playback. */ }
    }
    public boolean complete(String reference) {
        try {return forReference(reference).cache.complete(reference);} catch (IOException error) {return false;}
    }
    public void clearCache() throws IOException {session().cache.clear();}
    public InputStream cachedCover(Song song) {
        if (!VitracciaSong.isRemote(song)) {return null;}
        try {
            File file = forReference(song.data).cache.coverFile(song.data);
            return file.isFile() ? new FileInputStream(file) : null;
        } catch (IOException error) {return null;}
    }
    public InputStream cover(Song song) throws IOException {
        Session active = forReference(song.data);
        String id = VitracciaSong.cover(song.data);
        if (id == null || id.isEmpty()) {return null;}
        File file = active.cache.coverFile(song.data);
        if (!file.isFile()) {
            try (Response response = active.client.cover(id)) {
                if (!response.header("Content-Type", "").startsWith("image/") || response.body() == null) {throw new IOException("Copertina del servizio streaming non disponibile.");}
                byte[] bytes = VitracciaAudioCache.readAtMost(response.body().byteStream(), 4 * 1024 * 1024 + 1);
                if (bytes.length > 4 * 1024 * 1024) {throw new IOException("Copertina del servizio streaming troppo grande.");}
                active.cache.putCover(song.data, bytes);
            }
        }
        return active.closed ? null : new FileInputStream(file);
    }
    public void requestCover(Song song, Consumer<Boolean> callback) {
        images.execute(() -> {
            boolean found = false;
            try (InputStream input = cover(song)) {found = input != null;}
            catch (IOException ignored) {}
            boolean available = found;
            new Handler(Looper.getMainLooper()).post(() -> callback.accept(available));
        });
    }
    public void playbackError(IOException error) {
        String message = error instanceof StreamingException ? error.getMessage()
                : "Impossibile leggere l'audio del servizio. Controlla rete e collegamento nelle impostazioni.";
        SafeToast.show(context, message);
    }
    public void label(Consumer<String> callback) {
        images.execute(() -> {
            String name = context.getString(com.poupa.vinylmusicplayer.R.string.streaming_online);
            try {VitracciaVault.Config config = config(); if (config != null) {name = StreamingProvider.saved(config.provider).label;}}
            catch (IOException ignored) {}
            String label = name;
            new Handler(Looper.getMainLooper()).post(() -> callback.accept(label));
        });
    }
}
