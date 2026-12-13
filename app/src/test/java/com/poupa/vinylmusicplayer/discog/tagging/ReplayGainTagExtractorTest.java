package com.poupa.vinylmusicplayer.discog.tagging;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** ReplayGain from TagLib's property map and from the LAME header (PB-048, PB-017) */
public class ReplayGainTagExtractorTest {
    private static final float DELTA = 1e-4f;

    @Test
    public void valuesInDecibelsAreParsedAsBefore() {
        assertEquals(-6.48f, ReplayGainTagExtractor.parseFloat("-6.48 dB"), DELTA);
        assertEquals(3.2f, ReplayGainTagExtractor.parseFloat("+3.20 dB"), DELTA);
        assertEquals(0.988553f, ReplayGainTagExtractor.parseFloat("0.988553"), DELTA);
        assertEquals(0f, ReplayGainTagExtractor.parseFloat("loud"), DELTA);
        assertEquals(0f, ReplayGainTagExtractor.parseFloat(""), DELTA);
    }

    @Test
    public void vorbisNamesCoverEveryFormat() {
        // TagLib gives these keys for Vorbis comments, APE items, ID3v2 TXXX frames (description in upper case)
        // and MP4 iTunes atoms
        final Map<String, String[]> map = new HashMap<>();
        map.put("REPLAYGAIN_TRACK_GAIN", new String[]{"-6.48 dB"});
        map.put("REPLAYGAIN_TRACK_PEAK", new String[]{"0.988553"});
        map.put("REPLAYGAIN_ALBUM_GAIN", new String[]{"-7.01 dB"});
        map.put("replaygain_album_peak", new String[]{"1.000000"});
        final ReplayGainTagExtractor.ReplayGainValues values =
                ReplayGainTagExtractor.toValues(ReplayGainTagExtractor.parseTags(new TagValues(map)));
        assertEquals(-6.48f, values.track, DELTA);
        assertEquals(0.988553f, values.peakTrack, DELTA);
        assertEquals(-7.01f, values.album, DELTA);
        assertEquals(1.0f, values.peakAlbum, DELTA);
    }

    @Test
    public void iTunesNamesWithThePrefixAreAFallback() {
        final Map<String, String[]> map = new HashMap<>();
        map.put("----:com.apple.iTunes:replaygain_track_gain", new String[]{"-2.5 dB"});
        map.put("----:com.apple.iTunes:REPLAYGAIN_ALBUM_GAIN", new String[]{"-9 dB"});
        map.put("REPLAYGAIN_ALBUM_GAIN", new String[]{"-3 dB"});
        final Map<String, Float> tags = ReplayGainTagExtractor.parseTags(new TagValues(map));
        assertEquals(-2.5f, tags.get(ReplayGainTagExtractor.REPLAYGAIN_TRACK_GAIN), DELTA);
        assertEquals(-3f, tags.get(ReplayGainTagExtractor.REPLAYGAIN_ALBUM_GAIN), DELTA);
        assertEquals(2, tags.size());
    }

    @Test
    public void missingValuesKeepTheDefaults() {
        final ReplayGainTagExtractor.ReplayGainValues values =
                ReplayGainTagExtractor.toValues(ReplayGainTagExtractor.parseTags(TagValues.EMPTY));
        assertEquals(0f, values.track, DELTA);
        assertEquals(0f, values.album, DELTA);
        assertEquals(1f, values.peakTrack, DELTA);
        assertEquals(1f, values.peakAlbum, DELTA);
    }

    /** First bytes of an MP3 file with a LAME header: frame header, Info frame, LAME extension */
    private static byte[] lameHead(final int flags, final float peak, final int radio, final int audiophile) {
        final byte[] head = new byte[ReplayGainTagExtractor.LAME_HEADER_END];
        head[0] = (byte) 0xFF;
        head[1] = (byte) 0xFB; // MPEG-1 Layer 3
        System.arraycopy("Info".getBytes(StandardCharsets.ISO_8859_1), 0, head, 0x24, 4);
        putBe(head, 0x28, flags, 4);
        putBe(head, 0xA7, Float.floatToIntBits(peak), 4);
        putBe(head, 0xAB, radio, 2);
        putBe(head, 0xAD, audiophile, 2);
        return head;
    }

    private static void putBe(final byte[] b, final int offset, final int value, final int size) {
        for (int i = 0; i < size; i++) {
            b[offset + i] = (byte) (value >>> (8 * (size - 1 - i)));
        }
    }

    @Test
    public void lameHeaderGivesTrackAndAlbumGain() {
        // radio: name code 1, originator 3, sign set, 6.5 dB; audiophile: name code 2, 2.1 dB
        final byte[] head = lameHead(0x0F, 0.95f, 0x2000 | 0x0C00 | 0x0200 | 65, 0x4000 | 21);
        final Map<String, Float> tags = ReplayGainTagExtractor.parseLameHeader(head);
        assertEquals(-6.5f, tags.get(ReplayGainTagExtractor.REPLAYGAIN_TRACK_GAIN), DELTA);
        assertEquals(2.1f, tags.get(ReplayGainTagExtractor.REPLAYGAIN_ALBUM_GAIN), DELTA);
        assertEquals(0.95f, tags.get(ReplayGainTagExtractor.REPLAYGAIN_TRACK_PEAK), DELTA);
        assertEquals(0.95f, tags.get(ReplayGainTagExtractor.REPLAYGAIN_ALBUM_PEAK), DELTA);
    }

    @Test
    public void lameFieldsWithoutTheirNameCodeAreIgnored() {
        // gains not set (name code 0) and peak not computed (0), as LAME writes by default without --replaygain
        final Map<String, Float> tags = ReplayGainTagExtractor.parseLameHeader(lameHead(0x0F, 0f, 65, 21));
        assertTrue(tags.isEmpty());
    }

    @Test
    public void noLameHeaderNoValues() {
        final byte[] head = lameHead(0x0F, 0.95f, 0x2000 | 65, 0x4000 | 21);
        assertTrue(ReplayGainTagExtractor.parseLameHeader(null).isEmpty());
        assertTrue(ReplayGainTagExtractor.parseLameHeader(new byte[10]).isEmpty());

        final byte[] id3First = head.clone();
        System.arraycopy("ID3".getBytes(StandardCharsets.ISO_8859_1), 0, id3First, 0, 3);
        assertTrue(ReplayGainTagExtractor.parseLameHeader(id3First).isEmpty());

        final byte[] noInfo = head.clone();
        noInfo[0x24] = 'X';
        assertTrue(ReplayGainTagExtractor.parseLameHeader(noInfo).isEmpty());

        // without the table of contents the LAME extension is elsewhere
        assertTrue(ReplayGainTagExtractor.parseLameHeader(lameHead(0x0B, 0.95f, 0x2000 | 65, 0x4000 | 21)).isEmpty());
    }
}
