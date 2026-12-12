package com.poupa.vinylmusicplayer.musicinfo.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** JSON of the MusicBrainz web service (https://musicbrainz.org/doc/MusicBrainz_API), only the fields we use */
public final class MusicBrainzModels {
    private MusicBrainzModels() {}

    public static class ArtistSearch {
        @Nullable public List<Artist> artists;
    }

    public static class Artist {
        public String id;
        public String name;
        public int score;
        @Nullable public List<Relation> relations;
    }

    public static class ReleaseGroupSearch {
        @SerializedName("release-groups")
        @Nullable public List<ReleaseGroup> releaseGroups;
    }

    public static class ReleaseGroup {
        public String id;
        public String title;
        public int score;
        @SerializedName("artist-credit")
        @Nullable public List<ArtistCredit> artistCredit;
        @Nullable public List<Relation> relations;
    }

    public static class ArtistCredit {
        public String name;
        @Nullable public Artist artist;
    }

    public static class Relation {
        /** e.g. "wikidata" for a URL, "composer", "lyricist", "writer", "producer", "performance" */
        public String type;
        @SerializedName("target-type")
        @Nullable public String targetType;
        @Nullable public Url url;
        @Nullable public Artist artist;
        @Nullable public Work work;
    }

    /** The composition a recording is a performance of, with its writers (work-level-rels) */
    public static class Work {
        public String id;
        public String title;
        @Nullable public List<Relation> relations;
    }

    public static class RecordingSearch {
        @Nullable public List<Recording> recordings;
    }

    public static class Recording {
        public String id;
        public String title;
        public int score;
        /** Milliseconds; null when MusicBrainz does not know it */
        @Nullable public Long length;
        @SerializedName("first-release-date")
        @Nullable public String firstReleaseDate;
        @SerializedName("artist-credit")
        @Nullable public List<ArtistCredit> artistCredit;
        @Nullable public List<String> isrcs;
        @Nullable public List<Genre> genres;
        @Nullable public List<Relation> relations;
    }

    public static class Genre {
        public String name;
        public int count;
    }

    public static class Url {
        public String resource;
    }
}
