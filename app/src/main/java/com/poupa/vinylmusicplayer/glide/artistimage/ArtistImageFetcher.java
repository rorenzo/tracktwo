package com.poupa.vinylmusicplayer.glide.artistimage;

import android.content.Context;

import androidx.annotation.NonNull;

import com.bumptech.glide.Priority;
import com.bumptech.glide.integration.okhttp3.OkHttpStreamFetcher;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.data.DataFetcher;
import com.bumptech.glide.load.model.GlideUrl;
import com.poupa.vinylmusicplayer.musicinfo.MusicInfoRepository;
import com.poupa.vinylmusicplayer.musicinfo.OnlineServices;
import com.poupa.vinylmusicplayer.util.MusicUtil;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

/**
 * Image of an artist from Wikimedia Commons, found through its Wikidata item (PB-045, SPEC-INFO-01).
 *
 * The lookup runs on the image thread of MusicInfoRepository and the answer comes back from there: Glide accepts
 * an asynchronous callback, so its own threads, which also decode the local covers, are never blocked by the
 * rate limit of MusicBrainz.
 *
 * @author Karim Abou Zeid (kabouzeid)
 */
public class ArtistImageFetcher implements DataFetcher<InputStream> {
    private final Context context;
    private final ArtistImage model;
    private volatile boolean isCancelled;
    private volatile OkHttpStreamFetcher streamFetcher;

    ArtistImageFetcher(@NonNull final Context context, @NonNull final ArtistImage model) {
        this.context = context;
        this.model = model;
    }

    @NonNull
    @Override
    public Class<InputStream> getDataClass() {
        return InputStream.class;
    }

    @NonNull
    @Override
    public DataSource getDataSource() {
        return DataSource.REMOTE;
    }

    @Override
    public void loadData(@NonNull final Priority priority, @NonNull final DataCallback<? super InputStream> callback) {
        if (MusicUtil.isArtistNameUnknown(model.artistName) || !OnlineServices.isAllowed(context, OnlineServices.Service.ARTIST_IMAGES)) {
            // Glide needs an answer in every case, or the request never ends
            callback.onLoadFailed(new IOException("Artist images off, or network not allowed now"));
            return;
        }
        final MusicInfoRepository repository = MusicInfoRepository.getInstance(context);
        repository.findArtistImage(model.artistName, () -> isCancelled, image -> {
            if (isCancelled) {
                callback.onLoadFailed(new IOException("Cancelled"));
            } else if (image == null) {
                callback.onLoadFailed(new FileNotFoundException("No image on Wikimedia Commons for " + model.artistName));
            } else {
                // Created and published under the lock of cancel(): a cancel in between cannot miss the download
                final OkHttpStreamFetcher fetcher;
                synchronized (this) {
                    if (isCancelled) {
                        callback.onLoadFailed(new IOException("Cancelled"));
                        return;
                    }
                    fetcher = new OkHttpStreamFetcher(repository.imageClient(), new GlideUrl(image.url));
                    streamFetcher = fetcher;
                }
                fetcher.loadData(priority, callback);
            }
        });
    }

    @Override
    public void cleanup() {
        final OkHttpStreamFetcher fetcher = streamFetcher;
        if (fetcher != null) {fetcher.cleanup();}
    }

    @Override
    public void cancel() {
        final OkHttpStreamFetcher fetcher;
        synchronized (this) {
            isCancelled = true;
            fetcher = streamFetcher;
        }
        if (fetcher != null) {fetcher.cancel();}
    }
}
