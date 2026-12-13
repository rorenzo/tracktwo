package com.poupa.vinylmusicplayer.util;

import android.annotation.TargetApi;
import android.app.Activity;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.UriPermission;
import android.net.Uri;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.documentfile.provider.DocumentFile;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.discog.tagging.FieldKey;
import com.poupa.vinylmusicplayer.discog.tagging.TagValues;
import com.poupa.vinylmusicplayer.model.Song;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class
SAFUtil {
    public static final String TAG = SAFUtil.class.getSimpleName();

    private static boolean isSAFRequired(File file) {
        return !file.canWrite();
    }

    public static boolean isSAFRequired(String path) {
        return isSAFRequired(new File(path));
    }

    public static boolean isSAFRequired(Song song) {
        return isSAFRequired(song.data);
    }

    public static boolean isSAFRequired(List<Song> songs) {
        for (Song song : songs) {
            if (isSAFRequired(song.data)) return true;
        }
        return false;
    }

    public static void saveTreeUri(Context context, Uri uri) {
        context.getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        PreferenceUtil.getInstance().setSAFSDCardUri(uri);
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    public static boolean isTreeUriSaved() {
        return !TextUtils.isEmpty(PreferenceUtil.getInstance().getSAFSDCardUri());
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    public static boolean isSDCardAccessGranted(Context context) {
        if (!isTreeUriSaved()) return false;

        String sdcardUri = PreferenceUtil.getInstance().getSAFSDCardUri();

        List<UriPermission> perms = context.getContentResolver().getPersistedUriPermissions();
        for (UriPermission perm : perms) {
            if (perm.getUri().toString().equals(sdcardUri) && perm.isWritePermission()) {
                return true;
            }
        }

        return false;
    }

    /**
     * https://github.com/vanilla-music/vanilla-music-tag-editor/commit/e00e87fef289f463b6682674aa54be834179ccf0#diff-d436417358d5dfbb06846746d43c47a5R359
     * Finds needed file through Document API for SAF. It's not optimized yet - you can still gain wrong URI on
     * files such as "/a/b/c.mp3" and "/b/a/c.mp3", but I consider it complete enough to be usable.
     *
     * @param dir      - document file representing current dir of search
     * @param segments - path segments that are left to find
     * @return URI for found file. Null if nothing found.
     */
    @Nullable
    private static Uri findDocument(@Nullable DocumentFile dir, @NonNull List<String> segments) {
        if (dir == null) {return null;}

        for (DocumentFile file : dir.listFiles()) {
            int index = segments.indexOf(file.getName());
            if (index == -1) {
                continue;
            }

            if (file.isDirectory()) {
                segments.remove(file.getName());
                return findDocument(file, segments);
            }

            if (file.isFile() && index == segments.size() - 1) {
                // got to the last part
                return file.getUri();
            }
        }

        return null;
    }

    private static Uri getUriFromSong(@NonNull final Song song) {
        return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, song.id);
    }

    /**
     * Opens the file of a song to read its tags with TagLib (PB-048): by its path first, the fastest, otherwise
     * through MediaStore (content URI), for example when the path is not readable by the app. TagLib needs only a
     * file descriptor, so the copy in a temporary file that jaudiotagger needed in the second case is gone.
     * @return null when neither works
     */
    @Nullable
    public static AutoCloseAudioFile loadReadOnlyAudioFile(Context context, @NonNull final Song song) {
        if (song.id == Song.EMPTY_SONG.id) {return null;}

        final AutoCloseAudioFile direct = loadReadOnlyAudioFile(new File(song.data));
        if (direct != null) {return direct;}

        try {
            final ParcelFileDescriptor descriptor = context.getContentResolver().openFileDescriptor(getUriFromSong(song), "r");
            if (descriptor != null) {return AutoCloseAudioFile.create(descriptor, song.data);}
        } catch (Exception e) {
            OopsHandler.collectStackTrace(e, "Original file: " + song.data);
        }
        return null;
    }

    /** @return the file open by its path for reading its tags, null when the app cannot open it */
    @Nullable
    public static AutoCloseAudioFile loadReadOnlyAudioFile(@NonNull final File file) {
        try {
            return AutoCloseAudioFile.create(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY), file.getPath());
        } catch (Exception e) {
            Log.w(TAG, "Could not open " + file.getPath(), e);
            return null;
        }
    }

    /**
     * Writes the fields edited in a tag editor and, if asked, the front cover into the file of a song (PB-048).
     *
     * The file is opened through MediaStore in "rw" mode, the route used before TagLib: on Android 11 and later
     * the tag editor has asked the user for write access to these files (MediaStore.createWriteRequest); up to
     * Android 10 the storage permission, and for an SD card the folder granted through SAFGuideActivity, cover
     * it. TagLib writes into that descriptor, in place: jaudiotagger needed a temporary copy (it wanted a
     * java.io.File), which was then copied back over the original.
     *
     * Failing safely: "rw" opens the file as it is, while "w" or "wt" could empty it before anything is written.
     * TagLib reads the file first and changes nothing when it does not recognise it or cannot write; the tags are
     * read back after the save. Any failure is shown with saf_write_failed and recorded for the bug report.
     *
     * @param edits fields to change, null to leave the tags alone
     * @param replaceCover true to replace the pictures with coverPng, or to remove them when coverPng is null
     * @return true when everything was saved
     */
    public static boolean write(@Nullable final Context context, @NonNull final Song song,
                                @Nullable final Map<FieldKey, String> edits,
                                final boolean replaceCover, @Nullable final byte[] coverPng) {
        if (context == null) {
            return false;
        }

        try (AutoCloseAudioFile audio = openReadWrite(context, song)) {
            final TagValues tags = audio.get();
            if (tags == null) {
                throw new IOException("TagLib cannot read " + song.data);
            }
            if (edits != null && !audio.save(tags.edited(edits))) {
                throw new IOException("TagLib could not save the tags of " + song.data);
            }
            if (replaceCover && !audio.saveFrontCover(coverPng)) {
                throw new IOException("TagLib could not save the cover of " + song.data);
            }
            if (audio.get() == null) {
                throw new IOException("Tags no longer readable after saving " + song.data);
            }
            return true;
        } catch (final Exception e) {
            OopsHandler.collectStackTrace(e);
            toast(context, String.format(context.getString(R.string.saf_write_failed), e.getLocalizedMessage()));
            return false;
        }
    }

    @NonNull
    private static AutoCloseAudioFile openReadWrite(@NonNull final Context context, @NonNull final Song song) throws IOException {
        final ParcelFileDescriptor descriptor = context.getContentResolver().openFileDescriptor(getUriFromSong(song), "rw");
        if (descriptor == null) {
            throw new FileNotFoundException(song.data);
        }
        return AutoCloseAudioFile.create(descriptor, song.data);
    }

    public static void delete(Context context, String path, Uri safUri) {
        if (isSAFRequired(path)) {
            deleteSAF(context, path, safUri);
        } else {
            try {
                deleteFile(path);
            } catch (NullPointerException e) {
                Log.e("MusicUtils", "Failed to find file " + path);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private static void deleteFile(String path) {
        new File(path).delete();
    }

    private static void deleteSAF(Context context, String path, Uri safUri) {
        Uri uri = null;

        if (context == null) {
            Log.e(TAG, "deleteSAF: context == null");
            return;
        }

        if (isTreeUriSaved()) {
            List<String> pathSegments = new ArrayList<>(Arrays.asList(path.split("/")));
            Uri sdcard = Uri.parse(PreferenceUtil.getInstance().getSAFSDCardUri());
            uri = findDocument(DocumentFile.fromTreeUri(context, sdcard), pathSegments);
        }

        if (uri == null) {
            uri = safUri;
        }

        if (uri == null) {
            Log.e(TAG, "deleteSAF: Can't get SAF URI");
            toast(context, context.getString(R.string.saf_error_uri));
            return;
        }

        try {
            DocumentsContract.deleteDocument(context.getContentResolver(), uri);
        } catch (final Exception e) {
            Log.e(TAG, "deleteSAF: Failed to delete a file descriptor provided by SAF", e);

            toast(context, String.format(context.getString(R.string.saf_delete_failed), e.getLocalizedMessage()));
        }
    }

    private static void toast(final Context context, final String message) {
        if (context instanceof Activity) {
            SafeToast.show(context, message);
        }
    }
}
