package com.poupa.vinylmusicplayer.musicinfo.model;

import androidx.annotation.Nullable;

import java.util.Map;

/** JSON of the ListenBrainz metadata API (https://listenbrainz.readthedocs.io), only the fields we use */
public final class ListenBrainzModels {
    private ListenBrainzModels() {}

    /** An item of GET /1/metadata/artist/ */
    public static class Artist {
        public String mbid;
        public String name;
        /** Links of the artist by type, e.g. "wikidata" -> "https://www.wikidata.org/wiki/Q191352" */
        @Nullable public Map<String, String> rels;
    }
}
