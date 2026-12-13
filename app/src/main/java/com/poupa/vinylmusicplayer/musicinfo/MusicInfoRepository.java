package com.poupa.vinylmusicplayer.musicinfo;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.poupa.vinylmusicplayer.BuildConfig;
import com.poupa.vinylmusicplayer.musicinfo.model.ListenBrainzModels;
import com.poupa.vinylmusicplayer.musicinfo.model.LrclibModels;
import com.poupa.vinylmusicplayer.musicinfo.model.MusicBrainzModels;
import com.poupa.vinylmusicplayer.musicinfo.model.WikiModels;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import okhttp3.Cache;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Artist biographies, album descriptions, artist images, album covers, lyrics and song information from open
 * services, without keys (PB-030, PB-041…PB-045, SPEC-INFO-01).
 *
 * Sources, all open and without key: MusicBrainz (identifiers), ListenBrainz (artist metadata),
 * Wikidata and Wikipedia (texts, CC BY-SA, credited under the text), Cover Art Archive (covers).
 * See {@link MusicInfoLookup} for the decisions.
 *
 * The requests run one after the other on a background thread; results are delivered on the main thread,
 * null when nothing reliable was found or the network failed.
 */
public final class MusicInfoRepository {
    private static final String TAG = "MusicInfo";

    /** Identification required by MusicBrainz and Wikimedia from every client: name, version and contact */
    static final String USER_AGENT = "TrackTwo/" + BuildConfig.VERSION_NAME + " ( https://github.com/rorenzo/TrackTwo )";

    /** MusicBrainz allows one request per second on average from a client */
    private static final long MUSICBRAINZ_INTERVAL_MS = 1100L;
    /** When MusicBrainz answers that it is busy (503), one more try after this delay */
    private static final long MUSICBRAINZ_RETRY_MS = 2000L;

    /** These informations change rarely: kept 30 days, also to stay within the limits of the services */
    private static final long CACHE_MAX_AGE_S = TimeUnit.DAYS.toSeconds(30);
    private static final long CACHE_SIZE = 50L * 1024 * 1024;

    private static final String SOURCE_LABEL = "Wikipedia";

    /** Delivers a result on the main thread */
    public interface Callback<T> {
        void onResult(@Nullable T result);
    }

    @Nullable
    private static volatile MusicInfoRepository instance;

    @NonNull
    public static MusicInfoRepository getInstance(@NonNull final Context context) {
        if (instance == null) {
            synchronized (MusicInfoRepository.class) {
                if (instance == null) {instance = new MusicInfoRepository(context.getApplicationContext());}
            }
        }
        return instance;
    }

    /** Texts asked by the screens, one after the other */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    /**
     * Lookups for the image loaders (artist images, missing covers): kept apart so that scrolling a large library
     * does not delay a biography, and never on the threads of Glide, which also decode the local covers
     */
    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final OkHttpClient imageClient;
    private final MusicInfoServices.MusicBrainz musicBrainz;
    private final MusicInfoServices.ListenBrainz listenBrainz;
    private final MusicInfoServices.Wiki wiki;
    private final MusicInfoServices.Wikidata wikidata;
    private final MusicInfoServices.Commons commons;
    private final MusicInfoServices.Lrclib lrclib;

    private final Object musicBrainzLock = new Object();
    private long lastMusicBrainzRequestAt = 0L; // guarded by musicBrainzLock

    private final Context appContext;

    private MusicInfoRepository(@NonNull final Context context) {
        appContext = context.getApplicationContext();
        final OkHttpClient base = createClient(context);
        // The JSON services: answers kept in the cache. Images go to Glide, which keeps them in its own cache
        final OkHttpClient client = base.newBuilder()
                .addInterceptor(chain -> chain.proceed(chain.request().newBuilder().header("Accept", "application/json").build()))
                .build();
        imageClient = base.newBuilder().cache(null).build();
        musicBrainz = retrofit(client, MusicInfoServices.MUSICBRAINZ_URL).create(MusicInfoServices.MusicBrainz.class);
        listenBrainz = retrofit(client, MusicInfoServices.LISTENBRAINZ_URL).create(MusicInfoServices.ListenBrainz.class);
        // Base URL not used: the Wikimedia calls give their whole URL
        wiki = retrofit(client, MusicInfoServices.WIKIDATA_URL).create(MusicInfoServices.Wiki.class);
        wikidata = retrofit(client, MusicInfoServices.WIKIDATA_URL).create(MusicInfoServices.Wikidata.class);
        commons = retrofit(client, MusicInfoServices.COMMONS_URL).create(MusicInfoServices.Commons.class);
        lrclib = retrofit(client, MusicInfoServices.LRCLIB_URL).create(MusicInfoServices.Lrclib.class);
    }

    /** Client for downloading images: identifies the app like the other requests (Wikimedia refuses anonymous ones) */
    @NonNull
    public OkHttpClient imageClient() {
        return imageClient;
    }

    @NonNull
    private static Retrofit retrofit(@NonNull final OkHttpClient client, @NonNull final String baseUrl) {
        return new Retrofit.Builder()
                .baseUrl(baseUrl)
                .callFactory(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }

    @NonNull
    private OkHttpClient createClient(@NonNull final Context context) {
        final OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                        .header("User-Agent", USER_AGENT)
                        .build()))
                .addInterceptor(this::retryWhenBusy)
                .addNetworkInterceptor(this::politeNetworkCall);
        final File cacheDir = new File(context.getCacheDir(), "okhttp-musicinfo");
        if (cacheDir.mkdirs() || cacheDir.isDirectory()) {
            builder.cache(new Cache(cacheDir, CACHE_SIZE));
        }
        return builder.build();
    }

    /** Network calls only (not the ones served by the cache): rate of MusicBrainz, retry when busy, caching */
    @NonNull
    private Response politeNetworkCall(@NonNull final Interceptor.Chain chain) throws IOException {
        // A network interceptor must call proceed() exactly once (OkHttp): the retry is in retryWhenBusy
        if (isMusicBrainz(chain.request())) {waitForMusicBrainz();}
        final Response response = chain.proceed(chain.request());
        // "Not found" is an answer too (LRCLIB without lyrics, an album without cover): kept, so it is not asked again
        if (!response.isSuccessful() && (response.code() != 404)) {return response;}
        // The services do not always allow caching: these answers are kept anyway (see CACHE_MAX_AGE_S)
        return response.newBuilder()
                .header("Cache-Control", "public, max-age=" + CACHE_MAX_AGE_S)
                .removeHeader("Pragma")
                .build();
    }

    /** MusicBrainz answers 503 when it is busy: one more try after a pause (application interceptor, may proceed twice) */
    @NonNull
    private Response retryWhenBusy(@NonNull final Interceptor.Chain chain) throws IOException {
        final Response response = chain.proceed(chain.request());
        if (!isMusicBrainz(chain.request()) || (response.code() != 503)) {return response;}
        response.close();
        SystemClock.sleep(MUSICBRAINZ_RETRY_MS);
        return chain.proceed(chain.request());
    }

    private static boolean isMusicBrainz(@NonNull final Request request) {
        return "musicbrainz.org".equals(request.url().host());
    }

    private void waitForMusicBrainz() {
        synchronized (musicBrainzLock) {
            final long wait = lastMusicBrainzRequestAt + MUSICBRAINZ_INTERVAL_MS - SystemClock.elapsedRealtime();
            if (wait > 0) {SystemClock.sleep(wait);}
            lastMusicBrainzRequestAt = SystemClock.elapsedRealtime();
        }
    }

    /**
     * Biography of an artist: the summary of its Wikipedia article in the given language (or English), as
     * Markdown with its source. Null if not found.
     */
    public void loadArtistBiography(@NonNull final String artistName, @Nullable final String language,
                                    @NonNull final Callback<String> callback) {
        final String lang = MusicInfoLookup.wikipediaLanguage(language);
        if (!OnlineServices.isAllowedOnDemand(OnlineServices.Service.WIKIPEDIA)) {deliver(callback, null); return;}
        executor.execute(() -> deliver(callback, allowed(OnlineServices.Service.WIKIPEDIA) ? artistBiography(artistName, lang) : null));
    }

    /** Description of an album: as {@link #loadArtistBiography}, from the article of the album */
    public void loadAlbumDescription(@NonNull final String albumTitle, @NonNull final String artistName,
                                     @Nullable final String language, @NonNull final Callback<String> callback) {
        final String lang = MusicInfoLookup.wikipediaLanguage(language);
        if (!OnlineServices.isAllowedOnDemand(OnlineServices.Service.WIKIPEDIA)) {deliver(callback, null); return;}
        executor.execute(() -> deliver(callback, allowed(OnlineServices.Service.WIKIPEDIA) ? albumDescription(albumTitle, artistName, lang) : null));
    }

    /** URL of the front cover of an album in the Cover Art Archive, null if the album is not found */
    public void findAlbumCoverUrl(@NonNull final String albumTitle, @NonNull final String artistName,
                                  @NonNull final Callback<String> callback) {
        if (!OnlineServices.isAllowedOnDemand(OnlineServices.Service.COVERS)) {deliver(callback, null); return;}
        executor.execute(() -> {
            String url = null;
            try {
                final MusicBrainzModels.ReleaseGroup releaseGroup = allowed(OnlineServices.Service.COVERS) ? findReleaseGroup(albumTitle, artistName) : null;
                if (releaseGroup != null) {url = MusicInfoLookup.coverArtUrl(releaseGroup.id);}
            } catch (final IOException | RuntimeException e) {
                Log.w(TAG, "Album cover not found: " + e);
            }
            deliver(callback, url);
        });
    }

    /** Lets a caller of the image lookups give up: a lookup still in the queue is then skipped */
    public interface Cancellable {
        boolean isCancelled();
    }

    /**
     * Image of an artist on Wikimedia Commons (PB-045), for the image loader: the result is delivered on the lookup
     * thread, not on the main thread, and is null when there is none or the service is off.
     */
    public void findArtistImage(@NonNull final String artistName, @NonNull final Cancellable caller,
                                @NonNull final Consumer<ArtistImageInfo> onResult) {
        if (!OnlineServices.isAllowedOnDemand(OnlineServices.Service.ARTIST_IMAGES)) {onResult.accept(null); return;}
        imageExecutor.execute(() -> onResult.accept((caller.isCancelled() || !allowed(OnlineServices.Service.ARTIST_IMAGES)) ? null : artistImage(artistName)));
    }

    /**
     * Downloaded cover of an album without a local one, already on the phone: no network, any thread (PB-043)
     */
    @Nullable
    public File cachedAlbumCover(@NonNull final String albumTitle, @NonNull final String artistName) {
        if (albumTitle.trim().isEmpty() || artistName.trim().isEmpty()) {return null;}
        return OnlineCovers.cover(appContext, OnlineCovers.key(albumTitle, artistName));
    }

    /**
     * Cover of an album from the Cover Art Archive (PB-043), for the image loaders: looked up on the image thread,
     * kept on the phone (OnlineCovers) and delivered from there; null when the album is unknown, has no cover, the
     * network failed or the service is off. An album without cover is not asked again for 30 days.
     */
    public void findAlbumCover(@NonNull final String albumTitle, @NonNull final String artistName,
                               @NonNull final Cancellable caller, @NonNull final Consumer<File> onResult) {
        final File cached = cachedAlbumCover(albumTitle, artistName);
        if (cached != null) {onResult.accept(cached); return;}
        if (albumTitle.trim().isEmpty() || artistName.trim().isEmpty()
                || !OnlineServices.isAllowedOnDemand(OnlineServices.Service.COVERS)) {
            onResult.accept(null);
            return;
        }
        imageExecutor.execute(() -> onResult.accept((caller.isCancelled() || !allowed(OnlineServices.Service.COVERS)) ? null : albumCover(albumTitle, artistName)));
    }

    @WorkerThread
    @Nullable
    private File albumCover(@NonNull final String albumTitle, @NonNull final String artistName) {
        final String key = OnlineCovers.key(albumTitle, artistName);
        // Asked again while queued: another request of the same album may have fetched it meanwhile
        final File cached = OnlineCovers.cover(appContext, key);
        if (cached != null) {return cached;}
        if (OnlineCovers.recentlyMissing(appContext, key, System.currentTimeMillis())) {return null;}
        try {
            final MusicBrainzModels.ReleaseGroup releaseGroup = findReleaseGroup(albumTitle, artistName);
            if (releaseGroup == null) {
                OnlineCovers.markMissing(appContext, key);
                return null;
            }
            final Request request = new Request.Builder().url(MusicInfoLookup.coverArtUrl(releaseGroup.id)).build();
            try (Response response = imageClient.newCall(request).execute()) {
                if (response.code() == 404) {
                    OnlineCovers.markMissing(appContext, key); // known album, no cover in the archive
                    return null;
                }
                if (!response.isSuccessful()) {return null;} // temporary: asked again next time
                return OnlineCovers.store(appContext, key, response.body().bytes());
            }
        } catch (final IOException | RuntimeException e) {
            Log.w(TAG, "Album cover not available: " + e);
            return null;
        }
    }

    /**
     * Lyrics of a song from LRCLIB (PB-042), on the main thread: LRC when synchronized, else plain text; null when
     * none, when the song is instrumental or the service is off. Asked only for songs without lyrics in the file.
     */
    public void loadLyrics(@NonNull final String title, @NonNull final String artistName, @NonNull final String albumTitle,
                           final long durationMs, @NonNull final Callback<String> callback) {
        if (title.trim().isEmpty() || artistName.trim().isEmpty()
                || !OnlineServices.isAllowedOnDemand(OnlineServices.Service.LYRICS)) {
            deliver(callback, null);
            return;
        }
        final int seconds = (int) Math.round(durationMs / 1000.0);
        executor.execute(() -> deliver(callback, allowed(OnlineServices.Service.LYRICS) ? lyrics(title, artistName, albumTitle, seconds) : null));
    }

    @WorkerThread
    @Nullable
    private String lyrics(@NonNull final String title, @NonNull final String artistName, @NonNull final String albumTitle,
                          final int seconds) {
        try {
            // Exact match first (title, artist, album, duration ±2 s on the server side), then a search by title and artist
            final String track = MusicInfoLookup.composed(title);
            final String artist = MusicInfoLookup.composed(artistName);
            final LrclibModels.Lyrics exact = body(lrclib.getLyrics(track, artist, MusicInfoLookup.composed(albumTitle), seconds));
            if (exact != null) {return MusicInfoLookup.lyricsText(exact);}
            return MusicInfoLookup.lyricsText(MusicInfoLookup.chooseLyrics(body(lrclib.searchLyrics(track, artist)), seconds));
        } catch (final IOException | RuntimeException e) {
            Log.w(TAG, "Lyrics not available: " + e);
            return null;
        }
    }

    /**
     * Information on a song from its recording on MusicBrainz (PB-044), on the main thread; null when the recording
     * is not found reliably or the service is off, {@link TrackInfo#UNAVAILABLE} when MusicBrainz did not answer
     */
    public void loadTrackInfo(@NonNull final String title, @NonNull final String artistName, final long durationMs,
                              @NonNull final Callback<TrackInfo> callback) {
        if (title.trim().isEmpty() || artistName.trim().isEmpty()
                || !OnlineServices.isAllowedOnDemand(OnlineServices.Service.TRACK_INFO)) {
            deliver(callback, null);
            return;
        }
        executor.execute(() -> deliver(callback, allowed(OnlineServices.Service.TRACK_INFO) ? trackInfo(title, artistName, durationMs) : null));
    }

    @WorkerThread
    @Nullable
    private TrackInfo trackInfo(@NonNull final String title, @NonNull final String artistName, final long durationMs) {
        try {
            // An HTTP failure (503 when MusicBrainz is busy, even after the retry) is not "not found"
            final MusicBrainzModels.RecordingSearch search = bodyOrThrow(musicBrainz.searchRecordings(
                    MusicInfoLookup.recordingQuery(title, artistName), MusicInfoLookup.RECORDING_SEARCH_LIMIT));
            final MusicBrainzModels.Recording found = MusicInfoLookup.bestRecording(
                    (search == null) ? null : search.recordings, title, artistName, durationMs);
            if (found == null) {return null;}
            final MusicBrainzModels.Recording full = body(musicBrainz.getRecording(found.id));
            return MusicInfoLookup.trackInfo((full == null) ? found : full);
        } catch (final IOException | RuntimeException e) {
            Log.w(TAG, "Song information not available: " + e);
            return TrackInfo.UNAVAILABLE;
        }
    }

    /** Credit of the image of an artist, as Markdown, on the main thread; null if there is no image (PB-045) */
    public void loadArtistImageCredit(@NonNull final String artistName, @NonNull final String label,
                                      @NonNull final Callback<String> callback) {
        if (!OnlineServices.isAllowedOnDemand(OnlineServices.Service.ARTIST_IMAGES)) {deliver(callback, null); return;}
        executor.execute(() -> {
            final ArtistImageInfo image = allowed(OnlineServices.Service.ARTIST_IMAGES) ? artistImage(artistName) : null;
            deliver(callback, (image == null) ? null : MusicInfoLookup.imageCredit(image, label));
        });
    }

    @WorkerThread
    @Nullable
    private ArtistImageInfo artistImage(@NonNull final String artistName) {
        try {
            final String wikidataId = artistWikidataId(artistName);
            if (wikidataId == null) {return null;}
            final String fileName = MusicInfoLookup.imageFileName(body(wikidata.getImageClaims(wikidataId)));
            if (fileName == null) {return null;}
            return MusicInfoLookup.artistImage(body(commons.getImageInfo("File:" + fileName)));
        } catch (final IOException | RuntimeException e) {
            Log.w(TAG, "Artist image not available: " + e);
            return null;
        }
    }

    /**
     * The gate checked again when a queued task starts: the user may have turned the switch off, or chosen "never",
     * while the task waited (PB-041)
     */
    private static boolean allowed(@NonNull final OnlineServices.Service service) {
        return OnlineServices.isAllowedOnDemand(service);
    }

    private <T> void deliver(@NonNull final Callback<T> callback, @Nullable final T result) {
        mainHandler.post(() -> callback.onResult(result));
    }

    @WorkerThread
    @Nullable
    private String artistBiography(@NonNull final String artistName, @NonNull final String lang) {
        try {
            return wikipediaText(artistWikidataId(artistName), lang);
        } catch (final IOException | RuntimeException e) {
            Log.w(TAG, "Biography not available: " + e);
            return null;
        }
    }

    /** @return the Wikidata item of an artist found by name on MusicBrainz, null if none is reliable */
    @WorkerThread
    @Nullable
    private String artistWikidataId(@NonNull final String artistName) throws IOException {
        if (artistName.trim().isEmpty()) {return null;}
        final MusicBrainzModels.ArtistSearch search = body(musicBrainz.searchArtists(
                MusicInfoLookup.artistQuery(artistName), MusicInfoLookup.SEARCH_LIMIT));
        final MusicBrainzModels.Artist artist = MusicInfoLookup.bestArtist((search == null) ? null : search.artists, artistName);
        if (artist == null) {return null;}

        final String wikidataId = wikidataIdFromListenBrainz(artist.id);
        if (wikidataId != null) {return wikidataId;}
        // ListenBrainz may lag behind MusicBrainz, or be unavailable: ask MusicBrainz itself
        final MusicBrainzModels.Artist full = body(musicBrainz.getArtist(artist.id));
        return (full == null) ? null : MusicInfoLookup.wikidataIdFromRelations(full.relations);
    }

    @WorkerThread
    @Nullable
    private String wikidataIdFromListenBrainz(@NonNull final String artistMbid) {
        try {
            final List<ListenBrainzModels.Artist> artists = body(listenBrainz.getArtists(artistMbid));
            if ((artists == null) || artists.isEmpty() || (artists.get(0).rels == null)) {return null;}
            return MusicInfoLookup.wikidataId(artists.get(0).rels.get("wikidata"));
        } catch (final IOException | RuntimeException e) {
            Log.w(TAG, "ListenBrainz not available: " + e);
            return null;
        }
    }

    @WorkerThread
    @Nullable
    private String albumDescription(@NonNull final String albumTitle, @NonNull final String artistName,
                                    @NonNull final String lang) {
        try {
            final MusicBrainzModels.ReleaseGroup releaseGroup = findReleaseGroup(albumTitle, artistName);
            if (releaseGroup == null) {return null;}
            final MusicBrainzModels.ReleaseGroup full = body(musicBrainz.getReleaseGroup(releaseGroup.id));
            return wikipediaText((full == null) ? null : MusicInfoLookup.wikidataIdFromRelations(full.relations), lang);
        } catch (final IOException | RuntimeException e) {
            Log.w(TAG, "Album description not available: " + e);
            return null;
        }
    }

    @WorkerThread
    @Nullable
    private MusicBrainzModels.ReleaseGroup findReleaseGroup(@NonNull final String albumTitle, @NonNull final String artistName)
            throws IOException {
        if (albumTitle.trim().isEmpty()) {return null;}
        // A failed search (busy, network) throws instead of looking like "not found": the cover lookup must not
        // record an album as without cover for 30 days because of a temporary failure
        final MusicBrainzModels.ReleaseGroupSearch search = bodyOrThrow(musicBrainz.searchReleaseGroups(
                MusicInfoLookup.releaseGroupQuery(albumTitle, artistName), MusicInfoLookup.SEARCH_LIMIT));
        return MusicInfoLookup.bestReleaseGroup((search == null) ? null : search.releaseGroups, albumTitle);
    }

    /** @return the summary of the Wikipedia article of a Wikidata item, in the given language or else in English */
    @WorkerThread
    @Nullable
    private String wikipediaText(@Nullable final String wikidataId, @NonNull final String lang) throws IOException {
        if (wikidataId == null) {return null;}
        final WikiModels.Entities entities = body(wiki.getEntities(MusicInfoLookup.wikidataSitelinksUrl(wikidataId, lang)));
        final Set<String> tried = new HashSet<>();
        for (final String language : new String[]{lang, MusicInfoLookup.FALLBACK_LANGUAGE}) {
            final String[] page = MusicInfoLookup.pickPage(entities, wikidataId, language);
            if ((page == null) || !tried.add(page[0] + ":" + page[1])) {continue;}
            final WikiModels.Summary summary = body(wiki.getSummary(MusicInfoLookup.wikipediaSummaryUrl(page[0], page[1])));
            if (MusicInfoLookup.isUsable(summary)) {return MusicInfoLookup.toMarkdown(summary, SOURCE_LABEL);}
        }
        return null;
    }

    @WorkerThread
    @Nullable
    private static <T> T bodyOrThrow(@NonNull final Call<T> call) throws IOException {
        final retrofit2.Response<T> response = call.execute();
        if (!response.isSuccessful()) {throw new IOException("HTTP " + response.code() + " from " + call.request().url().host());}
        return response.body();
    }

    @WorkerThread
    @Nullable
    private static <T> T body(@NonNull final Call<T> call) throws IOException {
        final retrofit2.Response<T> response = call.execute();
        return response.isSuccessful() ? response.body() : null;
    }
}
