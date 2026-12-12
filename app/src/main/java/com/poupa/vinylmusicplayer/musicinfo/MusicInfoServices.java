package com.poupa.vinylmusicplayer.musicinfo;

import com.poupa.vinylmusicplayer.musicinfo.model.ListenBrainzModels;
import com.poupa.vinylmusicplayer.musicinfo.model.LrclibModels;
import com.poupa.vinylmusicplayer.musicinfo.model.CommonsModels;
import com.poupa.vinylmusicplayer.musicinfo.model.MusicBrainzModels;
import com.poupa.vinylmusicplayer.musicinfo.model.WikiModels;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Url;

/**
 * Web services of the MetaBrainz ecosystem, of Wikimedia and LRCLIB, all open. None needs a
 * key. Only the operations of the contracts IF-02…IF-09 (docs/progetto/interfacce/), checked by ApiContractTest.
 * SPEC-INFO-01
 */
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

        @GET("recording/?fmt=json")
        Call<MusicBrainzModels.RecordingSearch> searchRecordings(@Query("query") String query, @Query("limit") int limit);

        @GET("recording/{mbid}?fmt=json&inc=artist-credits+releases+isrcs+genres+artist-rels+work-rels+work-level-rels")
        Call<MusicBrainzModels.Recording> getRecording(@Path("mbid") String mbid);
    }

    /** ListenBrainz: metadata of an artist, among which its Wikidata item */
    interface ListenBrainz {
        @GET("metadata/artist/?inc=artist")
        Call<List<ListenBrainzModels.Artist>> getArtists(@Query("artist_mbids") String mbids);
    }

    static final String WIKIDATA_URL = "https://www.wikidata.org/";
    static final String COMMONS_URL = "https://commons.wikimedia.org/";

    /** Wikidata: image of an item (property P18), the name of a file on Wikimedia Commons (PB-045) */
    interface Wikidata {
        @GET("w/api.php?action=wbgetclaims&format=json&property=P18")
        Call<WikiModels.Claims> getImageClaims(@Query("entity") String wikidataId);
    }

    /** Wikimedia Commons: thumbnail, author and licence of a file (PB-045) */
    interface Commons {
        @GET("w/api.php?action=query&format=json&formatversion=2&prop=imageinfo&iiprop=url|extmetadata"
                + "&iiurlwidth=" + MusicInfoLookup.ARTIST_IMAGE_WIDTH + "&iiextmetadatafilter=Artist|LicenseShortName|LicenseUrl")
        Call<CommonsModels.Query> getImageInfo(@Query("titles") String fileTitle);
    }

    static final String LRCLIB_URL = "https://lrclib.net/";

    /** LRCLIB: plain and synchronized lyrics (PB-042) */
    interface Lrclib {
        @GET("api/get")
        Call<LrclibModels.Lyrics> getLyrics(@Query("track_name") String title, @Query("artist_name") String artist,
                                           @Query("album_name") String album, @Query("duration") int durationSeconds);

        @GET("api/search")
        Call<List<LrclibModels.Lyrics>> searchLyrics(@Query("track_name") String title, @Query("artist_name") String artist);
    }

    /** Wikidata and Wikipedia: their host depends on the language, so the URL is given whole */
    interface Wiki {
        @GET
        Call<WikiModels.Entities> getEntities(@Url String url);

        @GET
        Call<WikiModels.Summary> getSummary(@Url String url);
    }
}
