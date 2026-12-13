// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: stable Android Auto IDs carry only profile/content identity, never authenticated stream URLs.
import okhttp3.HttpUrl;

public final class StreamingMediaId {
    private static final String PREFIX = "online:";
    public record Item(String profile, String kind, String id, String album, int offset) {}
    private StreamingMediaId() {}
    public static boolean online(String value) {return value != null && value.startsWith(PREFIX);}
    public static String create(String profile, String kind, String id, String album, int offset) {
        HttpUrl.Builder builder = new HttpUrl.Builder().scheme("https").host(profile).addPathSegment(kind).addPathSegment(id);
        if (album != null && !album.isEmpty()) {builder.addQueryParameter("album", album);}
        if (offset > 0) {builder.addQueryParameter("offset", Integer.toString(offset));}
        return PREFIX + builder.build();
    }
    public static Item parse(String value) {
        if (!online(value)) {throw new IllegalArgumentException("Not an online media ID");}
        HttpUrl url = HttpUrl.get(value.substring(PREFIX.length()));
        String offset = url.queryParameter("offset");
        return new Item(url.host(), url.pathSegments().get(0), url.pathSegments().size() > 1 ? url.pathSegments().get(1) : "",
                url.queryParameter("album"), offset == null ? 0 : Math.max(0, Integer.parseInt(offset)));
    }
}
