// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.service;

// SPEC-VIT-01 / IF-01: same provider-neutral catalog is browsable and playable with the phone UI closed.
import android.content.Context;
import android.support.v4.media.MediaBrowserCompat;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.vitraccia.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

final class StreamingBrowser {
    static MediaBrowserCompat.MediaItem root(Context context, VitracciaManager.Session session) {
        return BrowsableMediaItem.with(context).path(StreamingMediaId.create(session.profile, "root", "", null, 0))
                .title(session.provider.label).icon(R.drawable.ic_library_music_white_24dp).asBrowsable().build();
    }
    static List<MediaBrowserCompat.MediaItem> children(Context context, VitracciaManager.Session session, String mediaId) throws IOException {
        StreamingMediaId.Item item = StreamingMediaId.parse(mediaId);
        if (!item.profile().equals(session.profile)) {throw new IOException("Il collegamento streaming è cambiato.");}
        List<MediaBrowserCompat.MediaItem> rows = new ArrayList<>();
        JsonObject data;
        switch (item.kind()) {
            case "root":
                rows.add(BrowsableMediaItem.with(context).path(StreamingMediaId.create(session.profile, "artists", "", null, 0)).title(context.getString(R.string.streaming_artists)).icon(R.drawable.ic_person_white_24dp).asBrowsable().build());
                rows.add(BrowsableMediaItem.with(context).path(StreamingMediaId.create(session.profile, "albums", "", null, 0)).title(context.getString(R.string.streaming_albums)).icon(R.drawable.ic_album_white_24dp).asBrowsable().build());
                return rows;
            case "artists": data = session.client.artists(item.offset()); add(context, rows, SubsonicClient.array(data, "items"), session.profile, "artist"); break;
            case "albums": data = session.client.albums(item.offset()); add(context, rows, SubsonicClient.array(data, "items"), session.profile, "album"); break;
            case "artist":
                data = session.client.artist(item.id());
                if (!SubsonicClient.array(data, "albums").isEmpty() || !SubsonicClient.array(data, "top_tracks").isEmpty()) {
                    rows.add(BrowsableMediaItem.with(context).path(StreamingMediaId.create(session.profile, "artist-play", item.id(), null, 0)).title(context.getString(R.string.streaming_play_artist)).icon(R.drawable.ic_music_note_white_24dp).asPlayable().build());
                }
                add(context, rows, SubsonicClient.array(data, "albums"), session.profile, "album"); return rows;
            case "album":
                data = session.client.album(item.id()); add(context, rows, SubsonicClient.array(data, "tracks"), session.profile, "track"); return rows;
            default: throw new IOException("Pagina streaming non disponibile.");
        }
        if (data.has("has_more") && data.get("has_more").getAsBoolean()) {
            int next = (int) VitracciaSong.number(data, "next_offset");
            if (next > item.offset()) {rows.add(BrowsableMediaItem.with(context).path(StreamingMediaId.create(session.profile, item.kind(), "", null, next)).title(context.getString(R.string.streaming_more)).icon(R.drawable.ic_more_vert_white_24dp).asBrowsable().build());}
        }
        return rows;
    }
    static void add(Context context, List<MediaBrowserCompat.MediaItem> rows, JsonArray items, String profile, String kind) {
        for (JsonElement element : items) {
            if (!element.isJsonObject()) {continue;} JsonObject value = element.getAsJsonObject();
            String id = VitracciaSong.text(value, "id"); if (id.isEmpty()) {continue;}
            boolean playable = kind.equals("track");
            BrowsableMediaItem.Builder row = BrowsableMediaItem.with(context)
                    .path(StreamingMediaId.create(profile, kind, id, VitracciaSong.text(value, "album_id"), 0))
                    .title(VitracciaSong.text(value, playable ? "title" : "name")).subTitle(VitracciaSong.text(value, "artist_name"))
                    .icon(kind.equals("artist") ? R.drawable.ic_person_white_24dp : kind.equals("album") ? R.drawable.ic_album_white_24dp : R.drawable.ic_music_note_white_24dp);
            rows.add((playable ? row.asPlayable() : row.asBrowsable()).build());
        }
    }
    static List<Song> queue(VitracciaManager.Session session, StreamingMediaId.Item item, BooleanSupplier cancelled) throws IOException {
        if (!session.profile.equals(item.profile())) {throw new IOException("Il collegamento streaming è cambiato.");}
        if (item.kind().equals("artist-play")) {return RemoteVoiceSearch.artist(session.client, session.profile, item.id(), cancelled);}
        if (!item.kind().equals("track")) {return List.of();}
        if (item.album() != null && !item.album().isEmpty()) {
            return RemoteVoiceSearch.tracks(SubsonicClient.array(session.client.album(item.album()), "tracks"), session.profile);
        }
        return List.of(VitracciaSong.from(session.client.track(item.id()), session.profile));
    }
}
