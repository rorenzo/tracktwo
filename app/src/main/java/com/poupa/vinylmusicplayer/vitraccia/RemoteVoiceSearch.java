// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: the voice command builds a real queue, not a new text search screen on the phone.
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.poupa.vinylmusicplayer.model.Song;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.BooleanSupplier;

public final class RemoteVoiceSearch {
    private RemoteVoiceSearch() {}
    private static void check(BooleanSupplier cancelled) throws InterruptedIOException {
        if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) {throw new InterruptedIOException("Richiesta superata.");}
    }
    public static List<Song> tracks(JsonArray tracks, String profile) {
        List<Song> songs = new ArrayList<>();
        for (JsonElement value : tracks) {
            if (value.isJsonObject() && !VitracciaSong.text(value.getAsJsonObject(), "id").isEmpty()) {songs.add(VitracciaSong.from(value.getAsJsonObject(), profile));}
        }
        return songs;
    }
    private static JsonObject matching(JsonArray items, String name, String artist) {
        for (JsonElement item : items) {
            JsonObject data = item.getAsJsonObject();
            if (VoiceSelection.same(VitracciaSong.text(data, "name"), name)
                    && (artist.isEmpty() || VoiceSelection.same(VitracciaSong.text(data, "artist_name"), artist))) {return data;}
        }
        return null;
    }
    public static List<Song> artist(StreamingClient client, String profile, String id, BooleanSupplier cancelled) throws IOException {
        check(cancelled); JsonObject detail = client.artist(id); check(cancelled);
        LinkedHashMap<Long, Song> songs = new LinkedHashMap<>();
        for (JsonElement album : SubsonicClient.array(detail, "albums")) {
            check(cancelled); JsonObject result = client.album(VitracciaSong.text(album.getAsJsonObject(), "id"));
            for (JsonElement value : SubsonicClient.array(result, "tracks")) {
                JsonObject track = value.getAsJsonObject(), artist = SubsonicClient.object(detail, "artist");
                String trackArtist = VitracciaSong.text(track, "artist_id");
                String name = VitracciaSong.text(track, "artist_name"), expected = VitracciaSong.text(artist, "name");
                // A compilation can contain other artists: an artist command must not queue those songs.
                if (!trackArtist.isEmpty() ? !trackArtist.equals(id) : !name.isEmpty() && !expected.isEmpty() && !VoiceSelection.same(name, expected)) {continue;}
                Song song = VitracciaSong.from(track, profile); songs.putIfAbsent(song.id, song);
            }
        }
        if (songs.isEmpty()) {for (Song song : tracks(SubsonicClient.array(detail, "top_tracks"), profile)) {songs.putIfAbsent(song.id, song);}}
        check(cancelled); return new ArrayList<>(songs.values());
    }
    public static List<Song> resolve(StreamingClient client, String profile, VoiceSelection.Query query, BooleanSupplier cancelled) throws IOException {
        check(cancelled);
        if (query.empty()) {
            JsonArray albums = SubsonicClient.array(client.albums(0), "items"); check(cancelled);
            return albums.isEmpty() ? List.of() : tracks(SubsonicClient.array(client.album(VitracciaSong.text(albums.get(0).getAsJsonObject(), "id")), "tracks"), profile);
        }
        JsonObject result = client.search(query.term()); check(cancelled);
        List<Song> matched = tracks(SubsonicClient.array(result, "tracks"), profile);
        if (!query.title().isEmpty() || query.focus() == VoiceSelection.Focus.SONG) {return VoiceSelection.local(matched, query);}
        if (query.focus() == VoiceSelection.Focus.ANY && query.artist().isEmpty() && query.album().isEmpty()) {
            List<Song> exact = new ArrayList<>(); for (Song song : matched) {if (VoiceSelection.same(song.title, query.text())) {exact.add(song);}}
            if (!exact.isEmpty()) {return exact;}
        }
        String artistName = query.artist().isEmpty() ? query.term() : query.artist();
        if (query.album().isEmpty() && query.focus() != VoiceSelection.Focus.ALBUM) {
            JsonObject artist = matching(SubsonicClient.array(result, "artists"), artistName, "");
            if (artist != null) {return artist(client, profile, VitracciaSong.text(artist, "id"), cancelled);}
        }
        if (query.focus() != VoiceSelection.Focus.ARTIST) {
            JsonObject album = matching(SubsonicClient.array(result, "albums"), query.album().isEmpty() ? query.term() : query.album(), query.artist());
            if (album != null) {return tracks(SubsonicClient.array(client.album(VitracciaSong.text(album, "id")), "tracks"), profile);}
        }
        return VoiceSelection.local(matched, query);
    }
}
