package com.poupa.vinylmusicplayer.discog.tagging;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Name normalization at import (PB-046, VER-007) */
public class NameNormalizerTest {
    @Test
    public void spacesAndInvisibleCharactersAreCleaned() {
        assertEquals("Pinguini Tattici Nucleari", NameNormalizer.clean("  Pinguini  Tattici\tNucleari ​"));
        assertEquals("A B", NameNormalizer.clean("A​B"));
        assertEquals("è", NameNormalizer.clean("è")); // composed form
        assertEquals("", NameNormalizer.clean("﻿ "));
        assertNull(NameNormalizer.clean(null));
    }

    @Test
    public void cleanRemovesFormatCharactersInsideWordsAndKeepsJoiners() {
        assertEquals("Radio", NameNormalizer.clean("Ra\u00ADdio")); // soft hyphen
        assertEquals("Name", NameNormalizer.clean("\u200FName\u2060")); // direction mark, word joiner
        assertEquals("\u0645\u06CC\u200C\u062E\u0648\u0627\u0647\u0645", NameNormalizer.clean("\u0645\u06CC\u200C\u062E\u0648\u0627\u0647\u0645")); // ZWNJ
        assertEquals("\u0915\u094D\u200D\u0937", NameNormalizer.clean("\u0915\u094D\u200D\u0937")); // ZWJ
    }

    @Test
    public void featuringVariantsBecomeFeat() {
        assertEquals("Song (feat. X)", NameNormalizer.unifyFeaturing("Song (ft. X)"));
        assertEquals("Song (feat. X)", NameNormalizer.unifyFeaturing("Song (Featuring X)"));
        assertEquals("A feat. B", NameNormalizer.unifyFeaturing("A FT B"));
        assertEquals("A feat. B", NameNormalizer.unifyFeaturing("A feat B"));
    }

    @Test
    public void wordsContainingFeatStayIntact() {
        assertEquals("Aftermath", NameNormalizer.unifyFeaturing("Aftermath"));
        assertEquals("Defeat The Night", NameNormalizer.unifyFeaturing("Defeat The Night"));
        assertEquals("Soft Cell", NameNormalizer.unifyFeaturing("Soft Cell"));
        assertEquals("The Feat", NameNormalizer.unifyFeaturing("The Feat")); // not followed by a name
    }

    @Test
    public void guestsBecomeArtistsOfTheirOwn() {
        assertEquals(Arrays.asList("A", "B", "C", "D"), NameNormalizer.splitFeaturedArtists(Collections.singletonList("A feat. B, C & D")));
        assertEquals(Arrays.asList("Simon & Garfunkel"), NameNormalizer.splitFeaturedArtists(Collections.singletonList("Simon & Garfunkel")));
        // Repetitions removed, the first spelling kept
        assertEquals(Arrays.asList("A", "B"), NameNormalizer.splitFeaturedArtists(Arrays.asList("A feat. B", "a", "b")));
    }

    @Test
    public void theTrackNumberRepeatedInTheTitleIsRemoved() {
        assertEquals("Nevica", NameNormalizer.stripTrackNumber("05 - Nevica", 5));
        assertEquals("Nevica", NameNormalizer.stripTrackNumber("5. Nevica", 5));
        assertEquals("Nevica", NameNormalizer.stripTrackNumber("05_Nevica", 1005)); // disc in the thousands
        assertEquals("Nevica", NameNormalizer.stripTrackNumber("05-Nevica", 5));
    }

    @Test
    public void titlesThatOnlyLookNumberedStay() {
        assertEquals("05 - Nevica", NameNormalizer.stripTrackNumber("05 - Nevica", 4)); // another number
        assertEquals("7 Seconds", NameNormalizer.stripTrackNumber("7 Seconds", 7)); // no separator
        assertEquals("2.0", NameNormalizer.stripTrackNumber("2.0", 2)); // nothing left with a letter
        assertEquals("1999", NameNormalizer.stripTrackNumber("1999", 1));
        assertEquals("05 - Nevica", NameNormalizer.stripTrackNumber("05 - Nevica", 0)); // track unknown
    }

    @Test
    public void spellingsOfTheSameNameShareTheKey() {
        assertEquals(NameNormalizer.key("Beyoncé"), NameNormalizer.key("beyonce"));
        assertEquals(NameNormalizer.key("Fuori dall’hype"), NameNormalizer.key("FUORI DALL'HYPE "));
    }

    @Test
    public void theFirstSpellingInTheLibraryWins() {
        final NameCanonicalizer names = new NameCanonicalizer();
        assertEquals("Pinguini Tattici Nucleari", names.artist("Pinguini Tattici Nucleari"));
        assertEquals("Pinguini Tattici Nucleari", names.artist("PINGUINI TATTICI NUCLEARI"));
        assertEquals("Beyoncé", names.artist("Beyoncé"));
        assertEquals("Beyoncé", names.artist("Beyonce"));
        // Album names are unified only inside the same album
        assertEquals("Ahia!", names.album(1, "Ahia!"));
        assertEquals("Ahia!", names.album(1, "AHIA!"));
        assertEquals("AHIA!", names.album(2, "AHIA!"));
        names.clear();
        assertEquals("Beyonce", names.artist("Beyonce"));
    }

    /** PB-046: 10.000 songs in less than a second (here on the JVM of the build machine) */
    @Test
    public void tenThousandSongsTakeLessThanASecond() {
        final NameCanonicalizer names = new NameCanonicalizer();
        final List<String> results = new ArrayList<>();
        final long start = System.nanoTime();
        for (int i = 0; i < 10_000; i++) {
            final String title = NameNormalizer.stripTrackNumber(NameNormalizer.unifyFeaturing(NameNormalizer.clean(
                    String.format("%02d - Song %d (ft. Guest %d)", i % 20 + 1, i, i % 7))), i % 20 + 1);
            final List<String> artists = NameNormalizer.splitFeaturedArtists(Collections.singletonList(
                    NameNormalizer.unifyFeaturing(NameNormalizer.clean("Artist  " + (i % 300) + " feat. Guest " + (i % 7)))));
            for (final String artist : artists) {results.add(names.artist(artist));}
            results.add(names.album(i % 800, NameNormalizer.clean("Album " + (i % 800))));
            results.add(title);
        }
        final long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertTrue("normalization of 10000 songs took " + elapsedMs + " ms", elapsedMs < 1000);
        assertEquals(40_000, results.size());
    }
}
