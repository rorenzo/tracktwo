package com.poupa.vinylmusicplayer.discog.tagging;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * ReplayGain values of a song: from the tags, otherwise from the LAME header of an MP3 file.
 *
 * With TagLib (PB-048) the tags arrive as one property map whatever the format: Vorbis comments and APE items keep
 * their names, ID3v2 TXXX frames become their description in upper case, MP4 "----:com.apple.iTunes:" atoms their
 * name without the prefix. The four Vorbis names therefore cover what jaudiotagger read in three ways (Vorbis
 * fields, iTunes atoms, TXXX frames); the iTunes names with the prefix stay as a fallback, in case a version of
 * TagLib keeps the prefix. Pure: tested on the JVM.
 */
public class ReplayGainTagExtractor {
  // Normalize all tags using the Vorbis ones
  static final String REPLAYGAIN_TRACK_GAIN = "REPLAYGAIN_TRACK_GAIN";
  static final String REPLAYGAIN_ALBUM_GAIN = "REPLAYGAIN_ALBUM_GAIN";
  static final String REPLAYGAIN_TRACK_PEAK = "REPLAYGAIN_TRACK_PEAK";
  static final String REPLAYGAIN_ALBUM_PEAK = "REPLAYGAIN_ALBUM_PEAK";
  private static final String[] NAMES = {REPLAYGAIN_TRACK_GAIN, REPLAYGAIN_ALBUM_GAIN, REPLAYGAIN_TRACK_PEAK, REPLAYGAIN_ALBUM_PEAK};
  /** Prefix of the iTunes freeform atoms, in upper case as the keys of TagLib's property map */
  private static final String ITUNES_PREFIX = "----:COM.APPLE.ITUNES:";

  /** Bytes of the start of a file needed by {@link #parseLameHeader} */
  public static final int LAME_HEADER_END = 0xAF;

  public static class ReplayGainValues {float track = 0; float album = 0; float peakTrack = 1.0f; float peakAlbum = 1.0f;}

  /** @return the values found, with the defaults (gain 0 dB, peak 1) for the missing ones */
  @NonNull
  static ReplayGainValues toValues(@NonNull final Map<String, Float> tags) {
    ReplayGainValues result = new ReplayGainValues();
    if (tags.containsKey(REPLAYGAIN_TRACK_GAIN)) {
      result.track = tags.get(REPLAYGAIN_TRACK_GAIN);
    }
    if (tags.containsKey(REPLAYGAIN_TRACK_PEAK)) {
      result.peakTrack = tags.get(REPLAYGAIN_TRACK_PEAK);
    }
    if (tags.containsKey(REPLAYGAIN_ALBUM_GAIN)) {
      result.album = tags.get(REPLAYGAIN_ALBUM_GAIN);
    }
    if (tags.containsKey(REPLAYGAIN_ALBUM_PEAK)) {
      result.peakAlbum = tags.get(REPLAYGAIN_ALBUM_PEAK);
    }
    return result;
  }

  /**
   * @return the ReplayGain values in the tags, by Vorbis name; a value that is not a number counts as 0, as before
   * (a field present but unreadable is still a field: it does not send the search on to the LAME header)
   */
  @NonNull
  static Map<String, Float> parseTags(@NonNull final TagValues tags) {
    Map<String, Float> result = new HashMap<>();
    for (final String name : NAMES) {
      String value = tags.first(name);
      if (value == null) {value = tags.first(ITUNES_PREFIX + name);}
      if (value != null) {result.put(name, parseFloat(value));}
    }
    return result;
  }

  /**
   * ReplayGain in the LAME header of an MP3 file without ID3v2 tag: the Xing or Info frame right at the start
   * (MPEG-1 stereo, the header at 0x24) and the LAME extension after the table of contents.
   * Method taken from adrian-bl/bastp library; offsets as per http://gabriel.mp3-tech.org/mp3infotag.html:
   * peak at 0xA7 (4 bytes), radio (track) gain at 0xAB and audiophile (album) gain at 0xAD (2 bytes each, name
   * code in the top 3 bits, sign at 0x0200, 9 bits of tenths of dB).
   *
   * Two differences from the code before TagLib, which read the gains 8 bytes too far (it reused a 12-byte buffer
   * after the peak, so random bytes could pass as a gain) and checked the album name code on the track field:
   * the offsets are now those of the format, and the format flags must announce frames, bytes, table and quality,
   * the fields that sit before the extension. The peak is read as before, as a 32-bit float.
   *
   * @param head the first {@link #LAME_HEADER_END} bytes of the file at least
   */
  @NonNull
  static Map<String, Float> parseLameHeader(@Nullable final byte[] head) {
    Map<String, Float> tags = new HashMap<>();
    if (head == null || head.length < LAME_HEADER_END) {return tags;}
    // An MPEG audio frame must start the file: with an ID3v2 tag first, 0x24 is inside the tag
    if (b2u(head[0]) != 0xFF || (b2u(head[1]) & 0xE0) != 0xE0) {return tags;}

    final String lameMark = new String(head, 0x24, 4, StandardCharsets.ISO_8859_1);
    if (!lameMark.equals("Info") && !lameMark.equals("Xing")) {return tags;}
    final int allFields = 0x0F; // frames, bytes, table of contents, quality: 120 bytes before the extension
    if ((b2be32(head, 0x28) & allFields) != allFields) {return tags;}

    int rawPeak = b2be32(head, 0xA7);
    if (rawPeak != 0) {
      float peak = Float.intBitsToFloat(rawPeak);
      if (!Float.isNaN(peak)) {
        tags.put(REPLAYGAIN_TRACK_PEAK, peak);
        tags.put(REPLAYGAIN_ALBUM_PEAK, peak);
      }
    }

    int gtrk_raw = b2be16(head, 0xAB); // radio gain, the track gain value
    int galb_raw = b2be16(head, 0xAD); // audiophile gain, the album gain value

    float gtrk_val = (float) (gtrk_raw & 0x01FF) / 10;
    float galb_val = (float) (galb_raw & 0x01FF) / 10;

    gtrk_val = ((gtrk_raw & 0x0200) != 0 ? -1 * gtrk_val : gtrk_val);
    galb_val = ((galb_raw & 0x0200) != 0 ? -1 * galb_val : galb_val);

    if ((gtrk_raw & 0xE000) == 0x2000) { // name code 1: radio
      tags.put(REPLAYGAIN_TRACK_GAIN, gtrk_val);
    }
    if ((galb_raw & 0xE000) == 0x4000) { // name code 2: audiophile
      tags.put(REPLAYGAIN_ALBUM_GAIN, galb_val);
    }

    return tags;
  }

  private static int b2be32(@NonNull final byte[] b, final int offset) {
    return (b2u(b[offset]) << 24) | (b2u(b[offset + 1]) << 16) | (b2u(b[offset + 2]) << 8) | b2u(b[offset + 3]);
  }

  private static int b2be16(@NonNull final byte[] b, final int offset) {
    return (b2u(b[offset]) << 8) | b2u(b[offset + 1]);
  }

  private static int b2u(byte x) {
    return (x & 0xFF);
  }

  /** "-6.48 dB" gives -6.48: everything but digits, point and minus is dropped; 0 when nothing is left */
  static float parseFloat(String s) {
    float result = 0.0f;
    try {
      s = s.replaceAll("[^0-9.-]","");
      result = Float.parseFloat(s);
    } catch (Exception ignored) {
      // Not a number: 0, as before
    }

    return result;
  }
}
