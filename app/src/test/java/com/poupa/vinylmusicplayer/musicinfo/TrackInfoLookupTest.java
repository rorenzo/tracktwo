package com.poupa.vinylmusicplayer.musicinfo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.google.gson.Gson;
import com.poupa.vinylmusicplayer.musicinfo.model.MusicBrainzModels;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** Song information from the recording on MusicBrainz (PB-044) */
public class TrackInfoLookupTest {
    private static final Gson GSON = new Gson();

    private static MusicBrainzModels.Recording recording(final String id, final String title, final String artist,
                                                         final Long length, final int score) {
        return GSON.fromJson("{\"id\":\"" + id + "\",\"title\":\"" + title + "\",\"score\":" + score
                + (length == null ? "" : ",\"length\":" + length)
                + ",\"artist-credit\":[{\"name\":\"" + artist + "\",\"artist\":{\"name\":\"" + artist + "\"}}]}", MusicBrainzModels.Recording.class);
    }

    @Test
    public void sameTitleSameArtistAndCloseDuration() {
        final MusicBrainzModels.Recording live = recording("live", "Nevica", "Pinguini Tattici Nucleari", 260_000L, 100);
        final MusicBrainzModels.Recording studio = recording("studio", "Nevica", "Pinguini Tattici Nucleari", 221_500L, 90);
        assertSame(studio, MusicInfoLookup.bestRecording(Arrays.asList(live, studio), "nevica", "pinguini tattici nucleari", 222_000));
    }

    @Test
    public void otherTitlesArtistsOrDurationsDoNotMatch() {
        assertNull(MusicInfoLookup.bestRecording(Collections.singletonList(
                recording("a", "Nevica (live)", "Pinguini Tattici Nucleari", 222_000L, 100)), "Nevica", "Pinguini Tattici Nucleari", 222_000));
        assertNull(MusicInfoLookup.bestRecording(Collections.singletonList(
                recording("b", "Nevica", "Altri", 222_000L, 100)), "Nevica", "Pinguini Tattici Nucleari", 222_000));
        assertNull(MusicInfoLookup.bestRecording(Collections.singletonList(
                recording("c", "Nevica", "Pinguini Tattici Nucleari", 230_000L, 100)), "Nevica", "Pinguini Tattici Nucleari", 222_000));
        assertNull(MusicInfoLookup.bestRecording(null, "Nevica", "Pinguini Tattici Nucleari", 222_000));
    }

    @Test
    public void unknownDurationFallsBackOnTheScore() {
        final MusicBrainzModels.Recording low = recording("low", "Nevica", "Pinguini Tattici Nucleari", null, 70);
        final MusicBrainzModels.Recording high = recording("high", "Nevica", "Pinguini Tattici Nucleari", null, 95);
        assertSame(high, MusicInfoLookup.bestRecording(Arrays.asList(low, high), "Nevica", "Pinguini Tattici Nucleari", 222_000));
    }

    @Test
    public void writersProducersGenresAndCodes() {
        final MusicBrainzModels.Recording full = GSON.fromJson("{\"id\":\"r1\",\"title\":\"T\",\"first-release-date\":\"2019-11-15\","
                + "\"isrcs\":[\"ITABC1900001\"],"
                + "\"genres\":[{\"name\":\"pop\",\"count\":2},{\"name\":\"indie pop\",\"count\":5}],"
                + "\"relations\":["
                + "{\"type\":\"producer\",\"target-type\":\"artist\",\"artist\":{\"name\":\"Producer\"}},"
                + "{\"type\":\"performance\",\"target-type\":\"work\",\"work\":{\"id\":\"w\",\"title\":\"T\",\"relations\":["
                + "{\"type\":\"composer\",\"artist\":{\"name\":\"Riccardo\"}},"
                + "{\"type\":\"lyricist\",\"artist\":{\"name\":\"Riccardo\"}},"
                + "{\"type\":\"writer\",\"artist\":{\"name\":\"Nicola\"}}]}}]}", MusicBrainzModels.Recording.class);
        final TrackInfo info = MusicInfoLookup.trackInfo(full);
        assertEquals("2019-11-15", info.firstReleaseDate);
        assertEquals(Arrays.asList("Riccardo", "Nicola"), info.composers);
        assertEquals(Arrays.asList("Riccardo", "Nicola"), info.lyricists);
        assertEquals(Collections.singletonList("Producer"), info.producers);
        assertEquals(Arrays.asList("indie pop", "pop"), info.genres);
        assertEquals(Collections.singletonList("ITABC1900001"), info.isrcs);
        assertEquals("https://musicbrainz.org/recording/r1", info.url);
    }

    @Test
    public void aRecordingWithoutDetailsGivesEmptyLists() {
        final TrackInfo info = MusicInfoLookup.trackInfo(GSON.fromJson("{\"id\":\"r2\",\"title\":\"T\"}", MusicBrainzModels.Recording.class));
        assertNull(info.firstReleaseDate);
        assertEquals(Collections.emptyList(), info.composers);
        assertEquals(Collections.emptyList(), info.genres);
    }

    @Test
    public void theQueryQuotesTitleAndArtist() {
        assertEquals("recording:\"Say \\\"Hi\\\"\" AND artist:\"A\"", MusicInfoLookup.recordingQuery("Say \"Hi\"", "A"));
    }
}
