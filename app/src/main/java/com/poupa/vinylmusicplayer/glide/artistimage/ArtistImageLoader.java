package com.poupa.vinylmusicplayer.glide.artistimage;

import android.content.Context;

import androidx.annotation.NonNull;

import com.bumptech.glide.load.Options;
import com.bumptech.glide.load.model.ModelLoader;
import com.bumptech.glide.load.model.ModelLoaderFactory;
import com.bumptech.glide.load.model.MultiModelLoaderFactory;
import com.bumptech.glide.signature.ObjectKey;

import java.io.InputStream;

/**
 * Loader of the artist images from Wikimedia Commons (PB-045).
 *
 * @author Karim Abou Zeid (kabouzeid)
 */
public class ArtistImageLoader implements ModelLoader<ArtistImage, InputStream> {
    /**
     * The images of the service used before stay in the disk cache under the bare artist name: the prefix keeps them
     * apart, so that they are not shown again and age out of the cache
     */
    private static final String CACHE_KEY_PREFIX = "commons:";

    private final Context context;

    public ArtistImageLoader(@NonNull final Context context) {
        this.context = context;
    }

    @Override
    public LoadData<InputStream> buildLoadData(@NonNull ArtistImage model, int width, int height,
                                               @NonNull Options options) {
        return new LoadData<>(new ObjectKey(CACHE_KEY_PREFIX + model.artistName), new ArtistImageFetcher(context, model));
    }

    @Override
    public boolean handles(@NonNull ArtistImage model) {
        return true;
    }

    public static class Factory implements ModelLoaderFactory<ArtistImage, InputStream> {
        private final Context context;

        public Factory(@NonNull final Context context) {
            this.context = context.getApplicationContext();
        }

        @Override
        @NonNull
        public ModelLoader<ArtistImage, InputStream> build(@NonNull MultiModelLoaderFactory multiFactory) {
            return new ArtistImageLoader(context);
        }

        @Override
        public void teardown() {
        }
    }
}
