package com.poupa.vinylmusicplayer.musicinfo;

import com.poupa.vinylmusicplayer.musicinfo.model.ListenBrainzModels;
import com.poupa.vinylmusicplayer.musicinfo.model.MusicBrainzModels;
import com.poupa.vinylmusicplayer.musicinfo.model.WikiModels;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Url;

/** Web services of the MetaBrainz ecosystem and of Wikimedia, used in place of Last.fm. None needs a key. */
final class MusicInfoServices {
    private MusicInfoServices() {}

    static final String MUSICBRAINZ_URL = "https://musicbrainz.org/ws/2/";
    static final String LISTENBRAINZ_URL = "https://api.listenbrainz.org/1/";

    /** MusicBrainz: from the names of the library to identifiers (MBID), and links of a release group */
    interface MusicBrainz {
        @GET("artist/?fmt=json")
        Call<MusicBrainzModels.ArtistSearch> searchArtists(@Query("query") String query, @Query("limit") int limit);

        @GET("artist/{mbid}?fmt=json&inc=url-rels")
        Call<MusicBrainzModels.Artist> getArtist(@Path("mbid") String mbid);

        @GET("release-group/?fmt=json")
        Call<MusicBrainzModels.ReleaseGroupSearch> searchReleaseGroups(@Query("query") String query, @Query("limit") int limit);

        @GET("release-group/{mbid}?fmt=json&inc=url-rels")
        Call<MusicBrainzModels.ReleaseGroup> getReleaseGroup(@Path("mbid") String mbid);
    }

    /** ListenBrainz: metadata of an artist, among which its Wikidata item */
    interface ListenBrainz {
        @GET("metadata/artist/?inc=artist")
        Call<List<ListenBrainzModels.Artist>> getArtists(@Query("artist_mbids") String mbids);
    }

    /** Wikidata and Wikipedia: their host depends on the language, so the URL is given whole */
    interface Wiki {
        @GET
        Call<WikiModels.Entities> getEntities(@Url String url);

        @GET
        Call<WikiModels.Summary> getSummary(@Url String url);
    }
}
