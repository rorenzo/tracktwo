package com.poupa.vinylmusicplayer.musicinfo;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;

/**
 * Files of the covers downloaded from the Cover Art Archive (PB-043, SPEC-INFO-01).
 *
 * Local covers are not cached by Glide (they are read from the songs each time), so the downloaded ones are kept
 * here, one file per album: "<key>.img" for a cover, "<key>.none" when the album has no cover, so that it is not
 * looked up again for 30 days. The key is a hash of the album and artist names as the lookup compares them.
 * Total size bounded: the oldest files go first.
 */
final class OnlineCovers {
    private OnlineCovers() {}

    private static final String FOLDER = "online-covers";
    static final long MISSING_FOR_MS = TimeUnit.DAYS.toMillis(30);
    static final long MAX_BYTES = 150L * 1024 * 1024;

    /** @return the key of an album, the same for the spellings the lookup takes as equal */
    @NonNull
    static String key(@NonNull final String albumTitle, @NonNull final String artistName) {
        final String text = MusicInfoLookup.normalize(artistName) + "\n" + MusicInfoLookup.normalize(albumTitle);
        try {
            final byte[] digest = MessageDigest.getInstance("SHA-1").digest(text.getBytes(StandardCharsets.UTF_8));
            final StringBuilder hex = new StringBuilder(digest.length * 2);
            for (final byte b : digest) {hex.append(String.format("%02x", b));}
            return hex.toString();
        } catch (final NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // SHA-1 is always there on Android
        }
    }

    @NonNull
    private static File folder(@NonNull final Context context) {
        return new File(context.getCacheDir(), FOLDER);
    }

    /** @return the downloaded cover of an album, null if there is none (yet) */
    @Nullable
    static File cover(@NonNull final Context context, @NonNull final String key) {
        final File file = new File(folder(context), key + ".img");
        return file.isFile() ? file : null;
    }

    /** @return whether the album was found without a cover less than 30 days ago */
    static boolean recentlyMissing(@NonNull final Context context, @NonNull final String key, final long now) {
        final File marker = new File(folder(context), key + ".none");
        return marker.isFile() && ((now - marker.lastModified()) < MISSING_FOR_MS);
    }

    @WorkerThread
    static void markMissing(@NonNull final Context context, @NonNull final String key) {
        final File dir = folder(context);
        if (!dir.isDirectory() && !dir.mkdirs()) {return;}
        try {
            final File marker = new File(dir, key + ".none");
            if (!marker.createNewFile()) {marker.setLastModified(System.currentTimeMillis());}
        } catch (final IOException ignored) {} // only a cache
    }

    /** Writes the cover through a temporary file, so that a reader never sees half an image */
    @WorkerThread
    @Nullable
    static File store(@NonNull final Context context, @NonNull final String key, @NonNull final byte[] image) {
        final File dir = folder(context);
        if (!dir.isDirectory() && !dir.mkdirs()) {return null;}
        final File temporary = new File(dir, key + ".tmp");
        final File file = new File(dir, key + ".img");
        try (FileOutputStream out = new FileOutputStream(temporary)) {
            out.write(image);
        } catch (final IOException e) {
            //noinspection ResultOfMethodCallIgnored
            temporary.delete();
            return null;
        }
        if (!temporary.renameTo(file)) {return null;}
        trim(dir);
        return file;
    }

    /** Keeps the folder under MAX_BYTES, removing the least recently written files */
    private static void trim(@NonNull final File dir) {
        final File[] files = dir.listFiles();
        if (files == null) {return;}
        long total = 0;
        for (final File f : files) {total += f.length();}
        if (total <= MAX_BYTES) {return;}
        Arrays.sort(files, Comparator.comparingLong(File::lastModified));
        for (final File f : files) {
            if (total <= MAX_BYTES) {break;}
            total -= f.length();
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }
}
