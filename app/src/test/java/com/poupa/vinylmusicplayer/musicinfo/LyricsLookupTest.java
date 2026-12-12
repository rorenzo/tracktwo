package com.poupa.vinylmusicplayer.musicinfo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.poupa.vinylmusicplayer.musicinfo.model.LrclibModels;

import org.junit.Test;

import java.util.Arrays;

/** Lyrics from LRCLIB (PB-042) */
public class LyricsLookupTest {
    private static LrclibModels.Lyrics result(final double duration, final String plain, final String synced, final boolean instrumental) {
        final LrclibModels.Lyrics l = new LrclibModels.Lyrics();
        l.duration = duration;
        l.plainLyrics = plain;
        l.syncedLyrics = synced;
        l.instrumental = instrumental;
        return l;
    }

    @Test
    public void synchronizedTextWinsOverPlain() {
        assertEquals("[00:01.00]La", MusicInfoLookup.lyricsText(result(200, "La", "[00:01.00]La", false)));
        assertEquals("La", MusicInfoLookup.lyricsText(result(200, "La", "  ", false)));
    }

    @Test
    public void instrumentalOrEmptyHasNoText() {
        assertNull(MusicInfoLookup.lyricsText(result(200, "La", "[00:01.00]La", true)));
        assertNull(MusicInfoLookup.lyricsText(result(200, null, null, false)));
        assertNull(MusicInfoLookup.lyricsText(null));
    }

    @Test
    public void theClosestDurationWithinThreeSecondsIsChosen() {
        final LrclibModels.Lyrics far = result(210, "far", null, false);
        final LrclibModels.Lyrics near = result(201, "near", null, false);
        final LrclibModels.Lyrics nearer = result(199.5, "nearer", null, false);
        assertSame(nearer, MusicInfoLookup.chooseLyrics(Arrays.asList(far, near, nearer), 200));
        assertNull(MusicInfoLookup.chooseLyrics(Arrays.asList(far), 200));
        assertNull(MusicInfoLookup.chooseLyrics(null, 200));
    }

    @Test
    public void onATieTheSynchronizedOneWins() {
        final LrclibModels.Lyrics plain = result(201, "plain", null, false);
        final LrclibModels.Lyrics synced = result(199, "plain", "[00:01.00]x", false);
        assertSame(synced, MusicInfoLookup.chooseLyrics(Arrays.asList(plain, synced), 200));
    }

    @Test
    public void resultsWithoutTextAreSkippedButInstrumentalOnesCount() {
        final LrclibModels.Lyrics empty = result(200, null, null, false);
        final LrclibModels.Lyrics instrumental = result(201, null, null, true);
        assertSame(instrumental, MusicInfoLookup.chooseLyrics(Arrays.asList(empty, instrumental), 200));
        // An instrumental match gives no text: the player shows none
        assertNull(MusicInfoLookup.lyricsText(MusicInfoLookup.chooseLyrics(Arrays.asList(empty, instrumental), 200)));
    }
}
