package com.poupa.vinylmusicplayer.musicinfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

/** Information on a song from its recording on MusicBrainz (PB-044, SPEC-INFO-01); empty lists when unknown */
public final class TrackInfo {
    /** As MusicBrainz gives it: "yyyy", "yyyy-mm" or "yyyy-mm-dd"; null if unknown */
    @Nullable public final String firstReleaseDate;
    @NonNull public final List<String> composers;
    @NonNull public final List<String> lyricists;
    @NonNull public final List<String> producers;
    @NonNull public final List<String> genres;
    @NonNull public final List<String> isrcs;
    /** Page of the recording on MusicBrainz */
    @NonNull public final String url;

    /**
     * Given in place of the information when MusicBrainz did not answer (server busy, network down): a recording
     * that is not there is null, so the user is not told "not found" for what was only a failed call
     */
    public static final TrackInfo UNAVAILABLE = new TrackInfo(null, List.of(), List.of(), List.of(), List.of(), List.of(), "");

    TrackInfo(@Nullable final String firstReleaseDate, @NonNull final List<String> composers, @NonNull final List<String> lyricists,
              @NonNull final List<String> producers, @NonNull final List<String> genres, @NonNull final List<String> isrcs,
              @NonNull final String url) {
        this.firstReleaseDate = firstReleaseDate;
        this.composers = composers;
        this.lyricists = lyricists;
        this.producers = producers;
        this.genres = genres;
        this.isrcs = isrcs;
        this.url = url;
    }
}
