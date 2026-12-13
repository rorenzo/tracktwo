// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.service;

// SPEC-VIT-01: browsing/voice never do network IO on Android Auto's callback thread.
import android.Manifest;
import android.app.SearchManager;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.support.v4.media.MediaBrowserCompat;
import androidx.core.content.ContextCompat;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.discog.Discography;
import com.poupa.vinylmusicplayer.helper.SearchQueryHelper;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.vitraccia.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

final class OnlineMediaController implements AutoCloseable {
    static final String LOCAL_SEARCH = "local-search:";
    private final MusicService service;
    private final ExecutorService work = Executors.newFixedThreadPool(2);
    private final ExecutorService selections = Executors.newSingleThreadExecutor();
    private final AtomicLong selection = new AtomicLong();
    private volatile boolean closed;
    private StreamingRequestScope.Owner owner;
    private record Selection(long id, StreamingRequestScope.Owner owner) {}
    OnlineMediaController(MusicService service) {this.service = service;}
    synchronized void invalidate() {selection.incrementAndGet(); if (owner != null) {owner.cancel(); owner = null;}}
    private synchronized Selection begin() {invalidate(); owner = new StreamingRequestScope.Owner(); return new Selection(selection.get(), owner);}
    private void submit(Selection pending, Runnable action) {
        selections.execute(() -> {
            try (StreamingRequestScope scope = new StreamingRequestScope(pending.owner)) {if (!stale(pending.id)) {action.run();}}
            finally {pending.owner.finish(); synchronized (this) {if (owner == pending.owner) {owner = null;}}}
        });
    }
    private boolean stale(long request) {return closed || selection.get() != request || Thread.currentThread().isInterrupted();}
    private static VoiceSelection.Query query(String text, Bundle extras) {
        Bundle safe = extras == null ? Bundle.EMPTY : extras;
        String focus = safe.getString(MediaStore.EXTRA_MEDIA_FOCUS, "");
        VoiceSelection.Focus kind = MediaStore.Audio.Artists.ENTRY_CONTENT_TYPE.equals(focus) ? VoiceSelection.Focus.ARTIST
                : MediaStore.Audio.Albums.ENTRY_CONTENT_TYPE.equals(focus) ? VoiceSelection.Focus.ALBUM
                : MediaStore.Audio.Media.ENTRY_CONTENT_TYPE.equals(focus) ? VoiceSelection.Focus.SONG : VoiceSelection.Focus.ANY;
        return new VoiceSelection.Query(text, kind, safe.getString(MediaStore.EXTRA_MEDIA_ARTIST, ""),
                safe.getString(MediaStore.EXTRA_MEDIA_ALBUM, ""), safe.getString(MediaStore.EXTRA_MEDIA_TITLE, ""));
    }
    private boolean localPermission() {
        return ContextCompat.checkSelfPermission(service, Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }
    private List<Song> local(String text, Bundle extras) {
        if (!localPermission()) {return List.of();}
        Discography.getInstance().loadFromDatabaseIfNeeded();
        Bundle safe = extras == null ? new Bundle() : new Bundle(extras); safe.putString(SearchManager.QUERY, text == null ? "" : text);
        return new ArrayList<>(SearchQueryHelper.getSongs(safe.getString(MediaStore.EXTRA_MEDIA_FOCUS), safe));
    }
    private List<Song> remote(VoiceSelection.Query query, long request) throws IOException {
        VitracciaManager manager = VitracciaManager.get(service);
        if (manager.config() == null) {return List.of();}
        VitracciaManager.Session session = manager.session();
        return RemoteVoiceSearch.resolve(session.client, session.profile, query, () -> stale(request));
    }
    void voice(String text, Bundle extras, boolean start) {
        Selection pending = begin(); long request = pending.id; VoiceSelection.Query query = query(text, extras);
        service.searchConnecting();
        submit(pending, () -> {
            try {
                if (query.empty() && !service.getPlayingQueue().isEmpty()) {
                    synchronized (service) {if (!stale(request)) {if (start) {service.play();} else {service.updateMediaSessionPlaybackState();}}}
                    return;
                }
                List<Song> local = local(text, extras), songs = List.of(); IOException remoteError = null;
                boolean preferRemote = VitracciaSong.isRemote(service.getCurrentSong());
                if (preferRemote) {try {songs = remote(query, request);} catch (IOException unavailable) {remoteError = unavailable;}}
                if (songs.isEmpty()) {songs = local;}
                if (songs.isEmpty() && !preferRemote) {try {songs = remote(query, request);} catch (IOException unavailable) {remoteError = unavailable;}}
                if (stale(request)) {return;}
                if (songs.isEmpty()) {throw remoteError != null ? remoteError : new IOException(service.getString(R.string.streaming_no_match));}
                synchronized (service) {
                    if (!stale(request)) {service.openQueue(songs, 0, start);}
                }
            } catch (IOException | RuntimeException error) {error(request, error);}
        });
    }
    void playMediaId(String mediaId, boolean start) {
        Selection pending = begin(); long request = pending.id; service.searchConnecting();
        submit(pending, () -> {
            try {
                List<Song> songs; int position = 0;
                if (mediaId.startsWith(LOCAL_SEARCH)) {
                    long id = Long.parseLong(mediaId.substring(LOCAL_SEARCH.length()));
                    songs = new ArrayList<>();
                    for (Song song : local("", null)) {if (song.id == id) {songs.add(song); break;}}
                } else {
                    StreamingMediaId.Item item = StreamingMediaId.parse(mediaId);
                    VitracciaManager.Session session = VitracciaManager.get(service).session();
                    songs = StreamingBrowser.queue(session, item, () -> stale(request));
                    if (item.kind().equals("track")) {
                        position = -1;
                        for (int i = 0; i < songs.size(); i++) {if (VitracciaSong.track(songs.get(i).data).equals(item.id())) {position = i; break;}}
                        if (position < 0) {songs = List.of(VitracciaSong.from(session.client.track(item.id()), session.profile)); position = 0;}
                    }
                }
                if (songs.isEmpty()) {throw new IOException(service.getString(R.string.streaming_no_match));}
                synchronized (service) {if (!stale(request)) {service.openQueue(songs, position, start);}}
            } catch (IOException | RuntimeException error) {error(request, error);}
        });
    }
    private void error(long request, Exception error) {
        synchronized (service) {
            if (!stale(request)) {service.searchFailed(error instanceof StreamingException ? error.getMessage()
                    : error instanceof IOException && error.getMessage() != null ? error.getMessage() : service.getString(R.string.streaming_no_match));}
        }
    }
    void browse(String parent, Consumer<List<MediaBrowserCompat.MediaItem>> success, Runnable failure) {
        work.execute(() -> {
            try {
                List<MediaBrowserCompat.MediaItem> items;
                if (StreamingMediaId.online(parent)) {items = StreamingBrowser.children(service, VitracciaManager.get(service).session(), parent);}
                else {
                    try {items = service.localBrowserChildren(parent);} catch (SecurityException deniedLocalFiles) {items = new ArrayList<>();}
                    if (parent.equals(BrowsableMediaIDHelper.MEDIA_ID_ROOT) && VitracciaManager.get(service).config() != null) {
                        items.add(StreamingBrowser.root(service, VitracciaManager.get(service).session()));
                    }
                }
                List<MediaBrowserCompat.MediaItem> ready = items;
                if (!closed) {service.runOnUiThread(() -> {if (!closed) {success.accept(ready);}});}
            } catch (IOException | RuntimeException error) {if (!closed) {service.runOnUiThread(() -> {if (!closed) {failure.run();}});}}
        });
    }
    void search(String text, Bundle extras, Consumer<List<MediaBrowserCompat.MediaItem>> success, Runnable failure) {
        work.execute(() -> {
            List<MediaBrowserCompat.MediaItem> result = new ArrayList<>();
            try {
                for (Song song : local(text, extras)) {
                    result.add(BrowsableMediaItem.with(service).path(LOCAL_SEARCH + song.id).title(song.getTitle())
                            .subTitle(String.join(", ", song.artistNames)).icon(R.drawable.ic_music_note_white_24dp).asPlayable().build());
                }
                if (VitracciaManager.get(service).config() != null && text != null && !text.trim().isEmpty()) {
                    try {
                        VitracciaManager.Session session = VitracciaManager.get(service).session(); JsonObjectHolder.add(service, result, session, text);
                    } catch (IOException unavailable) {if (result.isEmpty()) {throw unavailable;}}
                }
                if (!closed) {service.runOnUiThread(() -> {if (!closed) {success.accept(result);}});}
            } catch (IOException | RuntimeException error) {if (!closed) {service.runOnUiThread(() -> {if (!closed) {failure.run();}});}}
        });
    }
    private static final class JsonObjectHolder {
        static void add(MusicService service, List<MediaBrowserCompat.MediaItem> result, VitracciaManager.Session session, String text) throws IOException {
            com.google.gson.JsonObject matches = session.client.search(text);
            StreamingBrowser.add(service, result, SubsonicClient.array(matches, "artists"), session.profile, "artist");
            StreamingBrowser.add(service, result, SubsonicClient.array(matches, "albums"), session.profile, "album");
            StreamingBrowser.add(service, result, SubsonicClient.array(matches, "tracks"), session.profile, "track");
        }
    }
    @Override public void close() {closed = true; invalidate(); work.shutdownNow(); selections.shutdownNow();}
}
