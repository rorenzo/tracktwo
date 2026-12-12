package com.poupa.vinylmusicplayer.discog.tagging;

import androidx.annotation.NonNull;

import java.util.HashMap;
import java.util.Map;

/**
 * The spelling already in the library for each artist and each album name (PB-046, SPEC-LIB-01).
 *
 * The first spelling seen for a key wins: a new import aligns to it. Album names are compared only inside the same
 * album of MediaStore, so two albums are never merged. Not thread safe: used under the lock of the library cache.
 */
public final class NameCanonicalizer {
    private final Map<String, String> artists = new HashMap<>();
    private final Map<String, String> albums = new HashMap<>();

    /** @return the spelling of this artist already in the library, or the given one, which becomes it */
    @NonNull
    public String artist(@NonNull final String name) {
        if (name.isEmpty()) {return name;}
        final String known = artists.putIfAbsent(NameNormalizer.key(name), name);
        return (known == null) ? name : known;
    }

    /** @return the spelling of the name of this album already in the library, or the given one */
    @NonNull
    public String album(final long albumId, @NonNull final String name) {
        if (name.isEmpty()) {return name;}
        final String known = albums.putIfAbsent(albumId + "\u0000" + NameNormalizer.key(name), name);
        return (known == null) ? name : known;
    }

    public void clear() {
        artists.clear();
        albums.clear();
    }
}
