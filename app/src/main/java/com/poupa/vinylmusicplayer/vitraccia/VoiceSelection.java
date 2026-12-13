// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: shared voice matching; structured constraints are ANDed, never unrelated OR matches.
import com.poupa.vinylmusicplayer.model.Song;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

public final class VoiceSelection {
    public enum Focus {ANY, ARTIST, ALBUM, SONG}
    public record Query(String text, Focus focus, String artist, String album, String title) {
        public Query {
            text = text == null ? "" : text.trim(); focus = focus == null ? Focus.ANY : focus;
            artist = artist == null ? "" : artist.trim(); album = album == null ? "" : album.trim(); title = title == null ? "" : title.trim();
            if (focus == Focus.ARTIST && artist.isEmpty()) {artist = text;}
            if (focus == Focus.ALBUM && album.isEmpty()) {album = text;}
            if (focus == Focus.SONG && title.isEmpty()) {title = text;}
        }
        public String term() {return !title.isEmpty() ? title : !album.isEmpty() ? album : !artist.isEmpty() ? artist : text;}
        public boolean empty() {return term().isEmpty();}
    }
    private VoiceSelection() {}
    public static String normalize(String text) {
        return Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFKD).replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim().replaceAll("\\s+", " ");
    }
    public static boolean same(String a, String b) {return !normalize(a).isEmpty() && normalize(a).equals(normalize(b));}
    public static boolean artist(Song song, String name) {
        return song.artistNames.stream().anyMatch(a -> same(a, name)) || song.albumArtistNames.stream().anyMatch(a -> same(a, name));
    }
    private static List<Song> filter(List<? extends Song> songs, Predicate<Song> predicate) {
        List<Song> result = new ArrayList<>(); for (Song song : songs) {if (predicate.test(song)) {result.add(song);}} return result;
    }
    public static List<Song> local(List<? extends Song> songs, Query query) {
        if (query.empty()) {return new ArrayList<>(songs);}
        if (!query.artist.isEmpty() || !query.album.isEmpty() || !query.title.isEmpty()) {
            return filter(songs, s -> (query.artist.isEmpty() || artist(s, query.artist))
                    && (query.album.isEmpty() || same(s.albumName, query.album)) && (query.title.isEmpty() || same(s.title, query.title)));
        }
        if (query.focus == Focus.ARTIST) {return filter(songs, s -> artist(s, query.text));}
        if (query.focus == Focus.ALBUM) {return filter(songs, s -> same(s.albumName, query.text));}
        List<Song> result = filter(songs, s -> same(s.title, query.text));
        if (!result.isEmpty() || query.focus == Focus.SONG) {return result;}
        result = filter(songs, s -> artist(s, query.text)); if (!result.isEmpty()) {return result;}
        result = filter(songs, s -> same(s.albumName, query.text)); if (!result.isEmpty()) {return result;}
        String[] words = normalize(query.text).split(" ");
        return filter(songs, s -> {
            String haystack = normalize(s.title + " " + s.albumName + " " + String.join(" ", s.artistNames));
            for (String word : words) {if (!haystack.contains(word)) {return false;}} return true;
        });
    }
}
