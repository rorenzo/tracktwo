package com.poupa.vinylmusicplayer.discog.tagging;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Tags read and written through TagLib's property map: the rules jaudiotagger had (PB-048, PB-017) */
public class TagValuesTest {
    private static TagValues tags(final String... keysAndValues) {
        final Map<String, String[]> map = new HashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            final String[] values = map.get(keysAndValues[i]);
            final String[] more = (values == null) ? new String[1] : Arrays.copyOf(values, values.length + 1);
            more[more.length - 1] = keysAndValues[i + 1];
            map.put(keysAndValues[i], more);
        }
        return new TagValues(map);
    }

    @Test
    public void keysAreUpperCaseAndNullsDropped() {
        final Map<String, String[]> map = new HashMap<>();
        map.put("title", new String[]{null, "Song"});
        map.put("EMPTY", new String[0]);
        map.put("NOTHING", null);
        final TagValues tags = new TagValues(map);
        assertEquals("Song", tags.first("TITLE"));
        assertEquals("Song", tags.first(FieldKey.TITLE));
        assertNull(tags.first("EMPTY"));
        assertEquals(Collections.emptyList(), tags.all("NOTHING"));
        assertFalse(tags.isEmpty());
        assertTrue(TagValues.EMPTY.isEmpty());
    }

    @Test
    public void textIsTrimmedWithTheDefaultWhenMissingOrBlank() {
        final TagValues tags = tags("TITLE", "  Song ", "ALBUM", "   ");
        assertEquals("Song", tags.text(FieldKey.TITLE, "from MediaStore"));
        assertEquals("from MediaStore", tags.text(FieldKey.ALBUM, "from MediaStore"));
        assertEquals("from MediaStore", tags.text(FieldKey.LYRICS, "from MediaStore"));
    }

    @Test
    public void namesKeepSeveralValuesAndSplitASingleOne() {
        assertEquals(List.of("A", "B"), tags("ARTIST", "A", "ARTIST", "B").names(FieldKey.ARTIST));
        // several values are not split further, as MultiValuesTagUtil.splitIfNeeded
        assertEquals(List.of("A;B", "C"), tags("ARTIST", "A;B", "ARTIST", "C").names(FieldKey.ARTIST));
        assertEquals(List.of("A", "B"), tags("ARTIST", "A ; B").names(FieldKey.ARTIST));
        // no artist in the file: empty, not the value of MediaStore (jaudiotagger's getAll)
        assertEquals(Collections.emptyList(), tags("TITLE", "x").names(FieldKey.ARTIST));
    }

    @Test
    public void albumArtistFallsBackOnTheJRiverName() {
        assertEquals(List.of("X"), tags("ALBUM ARTIST", "X").names(FieldKey.ALBUM_ARTIST));
        assertEquals(List.of("Y"), tags("ALBUM ARTIST", "X", "ALBUMARTIST", "Y").names(FieldKey.ALBUM_ARTIST));
    }

    @Test
    public void genresComeFromTheFirstValueSplitAtSemicolons() {
        assertEquals(List.of("Rock", "Pop"), tags("GENRE", "Rock; Pop", "GENRE", "Jazz").genres());
        assertEquals(Collections.emptyList(), tags("TITLE", "x").genres());
    }

    @Test
    public void trackAndDiscNumbersWithoutTheTotal() {
        final TagValues tags = tags("TRACKNUMBER", "3/12", "DISCNUMBER", " 02 ");
        assertEquals(3, tags.number(FieldKey.TRACK, 7));
        assertEquals(2, tags.number(FieldKey.DISC_NO, 7));
        assertEquals(7, tags("TRACKNUMBER", "A1").number(FieldKey.TRACK, 7));
        assertEquals(7, tags("TRACKNUMBER", "/12").number(FieldKey.TRACK, 7));
        assertEquals(7, TagValues.EMPTY.number(FieldKey.TRACK, 7));
        assertEquals("3", TagValues.numberPart("3/12"));
        assertEquals("03", TagValues.numberPart(" 03 "));
        assertNull(TagValues.numberPart(null));
    }

    @Test
    public void yearFromTheFirstFourCharacters() {
        assertEquals(2001, tags("DATE", "2001-05-03").year(0));
        assertEquals(1999, tags("DATE", " 1999 ").year(0));
        assertEquals(5, tags("DATE", "99").year(5));
        assertEquals(5, tags("DATE", "Mar. 2001").year(5));
        assertEquals(5, TagValues.EMPTY.year(5));
    }

    @Test
    public void lyricsWithOrWithoutDescription() {
        assertEquals("plain", tags("LYRICS", "plain", "LYRICS:ENG", "described").lyrics());
        assertEquals("described", tags("LYRICS:ENG", "described").lyrics());
        assertNull(tags("TITLE", "x").lyrics());
    }

    @Test
    public void editorTextIsWhatTheEditorsShowed() {
        final TagValues tags = tags("ARTIST", "A", "ARTIST", "B", "GENRE", "Rock;Pop", "TRACKNUMBER", "3/12",
                "DATE", "2001-05-03", "LYRICS:ENG", "la la");
        assertEquals("A\nB", tags.editorText(FieldKey.ARTIST));
        assertEquals("Rock\nPop", tags.editorText(FieldKey.GENRE));
        assertEquals("3", tags.editorText(FieldKey.TRACK));
        assertEquals("2001-05-03", tags.editorText(FieldKey.YEAR));
        assertEquals("la la", tags.editorText(FieldKey.LYRICS));
        assertNull(tags.editorText(FieldKey.TITLE));
    }

    private static Map<FieldKey, String> edits(final Object... keysAndValues) {
        final Map<FieldKey, String> edits = new EnumMap<>(FieldKey.class);
        for (int i = 0; i < keysAndValues.length; i += 2) {
            edits.put((FieldKey) keysAndValues[i], (String) keysAndValues[i + 1]);
        }
        return edits;
    }

    @Test
    public void editsKeepThePropertiesTheEditorDoesNotShow() {
        final TagValues tags = tags("TITLE", "Old", "REPLAYGAIN_TRACK_GAIN", "-6.48 dB", "COMMENT", "c",
                "MUSICBRAINZ_TRACKID", "id");
        final HashMap<String, String[]> saved = tags.edited(edits(FieldKey.TITLE, " New "));
        assertArrayEquals(new String[]{"New"}, saved.get("TITLE"));
        assertArrayEquals(new String[]{"-6.48 dB"}, saved.get("REPLAYGAIN_TRACK_GAIN"));
        assertArrayEquals(new String[]{"c"}, saved.get("COMMENT"));
        assertArrayEquals(new String[]{"id"}, saved.get("MUSICBRAINZ_TRACKID"));
        assertEquals(4, saved.size());
    }

    @Test
    public void unchangedFieldsStayAsInTheFile() {
        final TagValues tags = tags("GENRE", "Rock", "GENRE", "Pop", "TRACKNUMBER", "03/12", "LYRICS:ENG", "la la",
                "TITLE", " Spaced ");
        final HashMap<String, String[]> saved = tags.edited(edits(FieldKey.GENRE, "Rock", FieldKey.TRACK, "03",
                FieldKey.LYRICS, "la la", FieldKey.TITLE, "Spaced", FieldKey.ALBUM, ""));
        assertArrayEquals(new String[]{"Rock", "Pop"}, saved.get("GENRE"));
        assertArrayEquals(new String[]{"03/12"}, saved.get("TRACKNUMBER"));
        assertArrayEquals(new String[]{"la la"}, saved.get("LYRICS:ENG"));
        assertFalse(saved.containsKey("LYRICS"));
        assertArrayEquals(new String[]{" Spaced "}, saved.get("TITLE"));
        assertFalse(saved.containsKey("ALBUM"));
    }

    @Test
    public void blankValuesRemoveTheField() {
        final TagValues tags = tags("ALBUM", "x", "LYRICS", "a", "LYRICS:ENG", "b", "LYRICS:ITA", "c");
        final HashMap<String, String[]> saved = tags.edited(edits(FieldKey.ALBUM, "  ", FieldKey.LYRICS, ""));
        assertFalse(saved.containsKey("ALBUM"));
        assertFalse(saved.containsKey("LYRICS"));
        assertFalse(saved.containsKey("LYRICS:ENG"));
        assertFalse(saved.containsKey("LYRICS:ITA"));
    }

    @Test
    public void artistsBecomeOneValuePerLine() {
        final TagValues tags = tags("ARTIST", "Old", "ALBUM ARTIST", "JRiver");
        assertArrayEquals(new String[]{"A", "B"}, tags.edited(edits(FieldKey.ARTIST, "A\n B \n")).get("ARTIST"));
        assertArrayEquals(new String[]{"A", "B"}, tags.edited(edits(FieldKey.ARTIST, "A; B")).get("ARTIST"));
        final HashMap<String, String[]> saved = tags.edited(edits(FieldKey.ALBUM_ARTIST, "New"));
        assertArrayEquals(new String[]{"New"}, saved.get("ALBUMARTIST"));
        assertFalse(saved.containsKey("ALBUM ARTIST"));
    }

    @Test
    public void genresAreJoinedBySemicolons() {
        assertArrayEquals(new String[]{"Rock;Pop"}, tags("GENRE", "Jazz").edited(edits(FieldKey.GENRE, "Rock\nPop")).get("GENRE"));
    }

    @Test
    public void trackAndDiscKeepTheTotalOfTheFile() {
        final TagValues tags = tags("TRACKNUMBER", "3/12", "DISCNUMBER", "1");
        final HashMap<String, String[]> saved = tags.edited(edits(FieldKey.TRACK, "4", FieldKey.DISC_NO, "2"));
        assertArrayEquals(new String[]{"4/12"}, saved.get("TRACKNUMBER"));
        assertArrayEquals(new String[]{"2"}, saved.get("DISCNUMBER"));
        assertEquals("5/10", TagValues.mergeNumber("3/12", "5/10"));
        assertEquals("5", TagValues.mergeNumber(null, "5"));
        assertEquals("5", TagValues.mergeNumber("3/", "5"));
    }

    @Test
    public void numberedGenresHaveTheirId3Names() {
        assertEquals("Blues", Id3Genres.nameOf(0));
        assertEquals("Rock", Id3Genres.nameOf(17));
        assertEquals("Dance Hall", Id3Genres.nameOf(125));
        assertEquals("Psybient", Id3Genres.nameOf(191));
        assertNull(Id3Genres.nameOf(192));
        assertNull(Id3Genres.nameOf(-1));
    }
}
