package com.poupa.vinylmusicplayer.musicinfo.model;

import androidx.annotation.Nullable;

/** JSON of the LRCLIB API (https://lrclib.net/docs), only the fields we use */
public final class LrclibModels {
    private LrclibModels() {}

    public static class Lyrics {
        public long id;
        public String trackName;
        public String artistName;
        public String albumName;
        /** Seconds */
        public double duration;
        public boolean instrumental;
        @Nullable public String plainLyrics;
        /** LRC format: lines with [mm:ss.xx] times */
        @Nullable public String syncedLyrics;
    }
}
