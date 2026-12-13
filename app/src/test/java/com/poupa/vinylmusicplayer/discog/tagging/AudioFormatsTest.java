package com.poupa.vinylmusicplayer.discog.tagging;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.nio.charset.StandardCharsets;

/** Name of the format for the details of a song, from the first bytes of the file (PB-048) */
public class AudioFormatsTest {
    private static byte[] bytes(final int size, final Object... offsetsAndContents) {
        final byte[] b = new byte[size];
        for (int i = 0; i < offsetsAndContents.length; i += 2) {
            final int offset = (Integer) offsetsAndContents[i];
            final Object content = offsetsAndContents[i + 1];
            final byte[] part = (content instanceof String)
                    ? ((String) content).getBytes(StandardCharsets.ISO_8859_1)
                    : (byte[]) content;
            System.arraycopy(part, 0, b, offset, part.length);
        }
        return b;
    }

    private static byte[] raw(final int... values) {
        final byte[] b = new byte[values.length];
        for (int i = 0; i < values.length; i++) {b[i] = (byte) values[i];}
        return b;
    }

    @Test
    public void id3v2SizeIncludesHeaderAndFooter() {
        assertEquals(10 + 257, AudioFormats.id3v2Size(bytes(16, 0, "ID3", 3, raw(4, 0, 0, 0, 0, 2, 1))));
        assertEquals(20 + 257, AudioFormats.id3v2Size(bytes(16, 0, "ID3", 3, raw(4, 0, 0x10, 0, 0, 2, 1))));
        assertEquals(0, AudioFormats.id3v2Size(bytes(16, 0, "ID3", 3, raw(4, 0, 0, 0x80, 0, 2, 1))));
        assertEquals(0, AudioFormats.id3v2Size(bytes(16, 0, "fLaC")));
        assertEquals(0, AudioFormats.id3v2Size(bytes(5, 0, "ID3")));
    }

    @Test
    public void containersAreRecognised() {
        assertEquals("FLAC", AudioFormats.name(bytes(64, 0, "fLaC")));
        assertEquals("Ogg Vorbis", AudioFormats.name(bytes(64, 0, "OggS", 28, raw(1), 29, "vorbis")));
        assertEquals("Opus", AudioFormats.name(bytes(64, 0, "OggS", 28, "OpusHead")));
        assertEquals("Ogg FLAC", AudioFormats.name(bytes(64, 0, "OggS", 28, raw(0x7F), 29, "FLAC")));
        assertEquals("Ogg", AudioFormats.name(bytes(64, 0, "OggS")));
        assertEquals("MPEG-4", AudioFormats.name(bytes(64, 4, "ftypM4A ")));
        assertEquals("WAV", AudioFormats.name(bytes(64, 0, "RIFF", 8, "WAVE")));
        assertEquals("AIFF", AudioFormats.name(bytes(64, 0, "FORM", 8, "AIFF")));
        assertEquals("WavPack", AudioFormats.name(bytes(64, 0, "wvpk")));
        assertEquals("Monkey's Audio", AudioFormats.name(bytes(64, 0, "MAC ")));
        assertEquals("DSF", AudioFormats.name(bytes(64, 0, "DSD ")));
        assertEquals("Matroska", AudioFormats.name(raw(0x1A, 0x45, 0xDF, 0xA3, 0)));
        assertEquals("ASF (WMA)", AudioFormats.name(raw(0x30, 0x26, 0xB2, 0x75, 0x8E, 0x66, 0xCF, 0x11, 0)));
    }

    @Test
    public void mpegFramesAreNamedAsJaudiotaggerDid() {
        assertEquals("MPEG-1 Layer 3", AudioFormats.name(raw(0xFF, 0xFB, 0x90, 0x64)));
        assertEquals("MPEG-2 Layer 3", AudioFormats.name(raw(0xFF, 0xF3, 0x90, 0x64)));
        assertEquals("MPEG-2.5 Layer 3", AudioFormats.name(raw(0xFF, 0xE3, 0x90, 0x64)));
        assertEquals("MPEG-1 Layer 2", AudioFormats.name(raw(0xFF, 0xFD, 0x90, 0x64)));
        assertEquals("AAC (ADTS)", AudioFormats.name(raw(0xFF, 0xF1, 0x50, 0x80)));
    }

    @Test
    public void unknownBytesHaveNoName() {
        assertNull(AudioFormats.name(bytes(64, 0, "<html>")));
        assertNull(AudioFormats.name(raw(0xFF, 0xEB))); // reserved MPEG version
        assertNull(AudioFormats.name(new byte[0]));
    }
}
