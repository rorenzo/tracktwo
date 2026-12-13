// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: references survive queue persistence without embedding hosts, usernames or session tokens.
import com.google.gson.JsonObject;
import com.poupa.vinylmusicplayer.model.Song;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import okhttp3.HttpUrl;

public final class VitracciaSong {
    private VitracciaSong() {}
    private static final String PREFIX = "vitraccia:";
    public static boolean isRemote(Song song) {return isRemote(song.data);}
    public static boolean isRemote(String data) {return data.startsWith(PREFIX);}
    // HTTPS is only the parser's syntax: this URL is never sent over the network.
    private static HttpUrl ref(String data) {return HttpUrl.get(data.substring(PREFIX.length()));}
    public static String profile(String data) {return ref(data).host();}
    public static String track(String data) {return ref(data).pathSegments().get(0);}
    public static String cover(String data) {return ref(data).queryParameter("cover");}
    public static long size(String data) {
        try {String value = ref(data).queryParameter("size"); return value == null ? -1 : Long.parseLong(value);}
        catch (NumberFormatException invalid) {return -1;}
    }
    public static String text(JsonObject item, String key) {
        return item.has(key) && item.get(key).isJsonPrimitive() ? item.get(key).getAsString() : "";
    }
    public static long number(JsonObject item, String key) {
        try {return item.has(key) && !item.get(key).isJsonNull() ? item.get(key).getAsLong() : 0;}
        catch (RuntimeException invalid) {return 0;}
    }
    public static long id(String profile, String id) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest((profile + ":" + id).getBytes(StandardCharsets.UTF_8));
            long value = ByteBuffer.wrap(hash).getLong() | Long.MIN_VALUE;
            return value == -1 ? Long.MIN_VALUE : value;
        } catch (NoSuchAlgorithmException impossible) {throw new IllegalStateException(impossible);}
    }
    public static Song from(JsonObject track, String profile) {
        String remoteId = text(track, "id");
        if (remoteId.isEmpty()) {throw new IllegalArgumentException("Brano Vi-Traccia senza identificativo.");}
        HttpUrl.Builder reference = new HttpUrl.Builder().scheme("https").host(profile).addPathSegment(remoteId);
        String cover = text(track, "cover_art");
        if (!cover.isEmpty()) {reference.addQueryParameter("cover", cover);}
        if (number(track, "size_bytes") > 0) {reference.addQueryParameter("size", Long.toString(number(track, "size_bytes")));}
        String artist = text(track, "artist_name");
        Song song = new Song(id(profile, remoteId), text(track, "title"), (int) number(track, "track_number"),
                (int) number(track, "year"), number(track, "duration_seconds") * 1000,
                PREFIX + reference.build(), 0, 0, id(profile, "album:" + text(track, "album_id")),
                text(track, "album_name"), new ArrayList<>(artist.isEmpty() ? List.of() : List.of(artist)));
        song.discNumber = (int) number(track, "disc_number");
        return song;
    }
}
