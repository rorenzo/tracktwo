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
        public String type;
        @Nullable public Url url;
    }

    public static class Url {
        public String resource;
    }
}
