package com.poupa.vinylmusicplayer.discog.tagging;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.nio.charset.StandardCharsets;

/**
 * Name of the format of an audio file from its first bytes, for the details of a song (PB-048: TagLib gives bit
 * rate and sample rate but not the format, which jaudiotagger gave).
 *
 * Pure: the caller reads the bytes. A file starting with an ID3v2 tag (MP3, sometimes AAC or FLAC) needs a second
 * look after the tag: {@link #id3v2Size} says where the audio starts.
 */
public final class AudioFormats {
    private AudioFormats() {}

    /** Bytes to read for a name: enough for the codec identifier in the first Ogg page */
    public static final int HEAD_SIZE = 64;
    private static final byte[] ASF_GUID = {0x30, 0x26, (byte) 0xB2, 0x75, (byte) 0x8E, 0x66, (byte) 0xCF, 0x11};

    /**
     * @return the size of the ID3v2 tag at the start of the bytes, header and footer included, 0 when there is none.
     * The size is stored as a "synchsafe" integer: 4 bytes of 7 bits each.
     */
    public static long id3v2Size(@NonNull final byte[] head) {
        if (head.length < 10 || !startsWith(head, 0, "ID3")) {return 0;}
        long size = 0;
        for (int i = 6; i < 10; i++) {
            if ((head[i] & 0x80) != 0) {return 0;} // not synchsafe: not an ID3v2 header
            size = (size << 7) | (head[i] & 0x7F);
        }
        final boolean footer = (head[5] & 0x10) != 0;
        return 10 + size + (footer ? 10 : 0);
    }

    /** @return the name of the format of the audio data starting with these bytes, null when not recognised */
    @Nullable
    public static String name(@NonNull final byte[] b) {
        if (startsWith(b, 0, "fLaC")) {return "FLAC";}
        if (startsWith(b, 0, "OggS")) {return oggName(b);}
        if (startsWith(b, 4, "ftyp")) {return "MPEG-4";}
        if (startsWith(b, 0, "RIFF") && startsWith(b, 8, "WAVE")) {return "WAV";}
        if (startsWith(b, 0, "FORM") && startsWith(b, 8, "AIFF")) {return "AIFF";}
        if (startsWith(b, 0, "FORM") && startsWith(b, 8, "AIFC")) {return "AIFF-C";}
        if (startsWith(b, 0, "MAC ")) {return "Monkey's Audio";}
        if (startsWith(b, 0, "wvpk")) {return "WavPack";}
        if (startsWith(b, 0, "MPCK") || startsWith(b, 0, "MP+")) {return "Musepack";}
        if (startsWith(b, 0, "DSD ")) {return "DSF";}
        if (startsWith(b, 0, "FRM8")) {return "DSDIFF";}
        if (b.length >= 4 && (b[0] & 0xFF) == 0x1A && (b[1] & 0xFF) == 0x45 && (b[2] & 0xFF) == 0xDF && (b[3] & 0xFF) == 0xA3) {
            return "Matroska";
        }
        if (startsWith(b, 0, ASF_GUID)) {return "ASF (WMA)";}
        return mpegName(b);
    }

    /** Codec of the first packet of an Ogg stream, which starts at byte 28 of the first page */
    @NonNull
    private static String oggName(@NonNull final byte[] b) {
        if (startsWith(b, 29, "vorbis")) {return "Ogg Vorbis";}
        if (startsWith(b, 28, "OpusHead")) {return "Opus";}
        if (startsWith(b, 29, "FLAC")) {return "Ogg FLAC";}
        if (startsWith(b, 28, "Speex")) {return "Speex";}
        return "Ogg";
    }

    /**
     * MPEG audio frame header: 11 bits of sync, then version (2 bits) and layer (2 bits). The names are those
     * jaudiotagger gave ("MPEG-1 Layer 3"); layer 0 with sync is the ADTS header of AAC.
     */
    @Nullable
    private static String mpegName(@NonNull final byte[] b) {
        if (b.length < 2 || (b[0] & 0xFF) != 0xFF || (b[1] & 0xE0) != 0xE0) {return null;}
        final int version = (b[1] >> 3) & 0x03;
        final int layer = (b[1] >> 1) & 0x03;
        if (layer == 0) {return ((b[1] & 0x16) == 0x10) ? "AAC (ADTS)" : null;}
        final String versionName;
        switch (version) {
            case 0: versionName = "MPEG-2.5"; break;
            case 2: versionName = "MPEG-2"; break;
            case 3: versionName = "MPEG-1"; break;
            default: return null; // reserved
        }
        return versionName + " Layer " + (4 - layer);
    }

    private static boolean startsWith(@NonNull final byte[] b, final int offset, @NonNull final String ascii) {
        return startsWith(b, offset, ascii.getBytes(StandardCharsets.ISO_8859_1));
    }

    private static boolean startsWith(@NonNull final byte[] b, final int offset, @NonNull final byte[] prefix) {
        if (b.length < offset + prefix.length) {return false;}
        for (int i = 0; i < prefix.length; i++) {
            if (b[offset + i] != prefix[i]) {return false;}
        }
        return true;
    }
}
