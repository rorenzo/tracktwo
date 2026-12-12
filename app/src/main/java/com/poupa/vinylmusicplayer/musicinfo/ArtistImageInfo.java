package com.poupa.vinylmusicplayer.musicinfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Image of an artist on Wikimedia Commons, with what its licence asks to show (PB-045, SPEC-INFO-01) */
public final class ArtistImageInfo {
    /** Thumbnail to download */
    @NonNull public final String url;
    /** Author as plain text, null if Commons does not give one */
    @Nullable public final String author;
    /** Short name of the licence, e.g. "CC BY-SA 4.0"; null if Commons does not give one */
    @Nullable public final String license;
    /** Page of the file on Commons, where the full licence and history are */
    @Nullable public final String pageUrl;

    public ArtistImageInfo(@NonNull final String url, @Nullable final String author, @Nullable final String license,
                           @Nullable final String pageUrl) {
        this.url = url;
        this.author = author;
        this.license = license;
        this.pageUrl = pageUrl;
    }
}
