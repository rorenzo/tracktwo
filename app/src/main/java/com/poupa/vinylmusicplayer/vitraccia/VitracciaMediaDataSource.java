// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: Android's player sees authenticated, seekable bytes, never credentials in a stream URL.
import android.media.MediaDataSource;
import java.io.IOException;
import okhttp3.Call;

public final class VitracciaMediaDataSource extends MediaDataSource {
    private final VitracciaManager manager;
    private final VitracciaManager.Session session;
    private final String reference;
    private volatile boolean cacheOnly;
    private volatile boolean closed;
    private volatile Call activeCall;
    private boolean errorReported;
    public VitracciaMediaDataSource(VitracciaManager manager, String reference, boolean cacheOnly) throws IOException {
        this(manager, manager.forReference(reference), reference, cacheOnly);
    }
    VitracciaMediaDataSource(VitracciaManager manager, VitracciaManager.Session session, String reference, boolean cacheOnly) {
        this.manager = manager;
        this.session = session;
        this.reference = reference;
        this.cacheOnly = cacheOnly;
    }
    /**
     * Cache-only keeps the synchronous gapless preparation off the network. Once its player becomes current, a block
     * evicted or cleared since that preparation is fetched again instead of stopping the playback.
     */
    public void allowNetwork() {cacheOnly = false;}
    @Override public int readAt(long position, byte[] buffer, int offset, int size) throws IOException {
        if (closed || session.closed) {throw new IOException("Collegamento Vi-Traccia chiuso.");}
        try {return session.cache.read(reference, position, buffer, offset, size, !cacheOnly, call -> {
            activeCall = call;
            if (closed) {call.cancel();}
        });}
        catch (IOException error) {
            if (!closed && !session.closed && !errorReported && !cacheOnly) {errorReported = true; manager.playbackError(error);}
            throw error;
        }
    }
    @Override public long getSize() throws IOException {
        long known = session.cache.size(reference);
        return known >= 0 ? known : VitracciaSong.size(reference);
    }
    @Override public void close() {closed = true; Call call = activeCall; if (call != null) {call.cancel();}}
}
