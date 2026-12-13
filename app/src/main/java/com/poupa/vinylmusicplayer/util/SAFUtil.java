package com.poupa.vinylmusicplayer.util;

import android.annotation.TargetApi;
import android.app.Activity;
import android.content.ContentResolver;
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
     * The file is opened in "rw" mode through MediaStore, the route used before TagLib: on Android 11 and later
     * the tag editor has asked the user for write access to these files (MediaStore.createWriteRequest); up to
     * Android 10 the storage permission covers it, and a file the app cannot write by its path (SD card) is
     * opened through the folder granted in SAFGuideActivity (openReadWrite). TagLib writes into that descriptor,
     * in place: jaudiotagger needed a temporary copy (it wanted a java.io.File), which was then copied back over
     * the original.
     *
     * Failing safely: "rw" opens the file as it is, while "w" or "wt" could empty it before anything is written.
     * TagLib reads the file first and changes nothing when it does not recognise it or cannot write; the tags are
     * read back after the save. Any failure is shown with saf_write_failed and recorded for the bug report.
     *
     * Known limit, no rollback: when the new tag does not fit in the old one TagLib shifts the rest of the file in
     * place, without a temporary file and without reporting write errors, so a full disk, the app killed or the
     * SD card removed during the save can damage the audio. The jaudiotagger route rewrote the whole file in
     * place at every save. Replacing the file atomically needs a rename in its folder, which these descriptors
     * (MediaStore, SAF) do not give.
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
        final ContentResolver resolver = context.getContentResolver();
        ParcelFileDescriptor descriptor = null;
        // Up to Android 10 a file the app cannot write by its path (SD card) is why the editor asked for a folder
        // through SAFGuideActivity, and MediaStore does not open it for writing: up to Android 9 MediaProvider
        // requires WRITE_MEDIA_STORAGE, a system permission, for the files of a secondary volume. It is opened
        // through the granted folder; MediaStore stays the route otherwise, and from Android 11, where the editor
        // got the write access from MediaStore.createWriteRequest.
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q && isSAFRequired(song)) {
            try {
                final Uri document = documentInGrantedTree(context, song.data);
                if (document != null) {
                    descriptor = resolver.openFileDescriptor(document, "rw");
                }
            } catch (final FileNotFoundException | SecurityException | IllegalArgumentException e) {
                Log.w(TAG, "Cannot open " + song.data + " through the granted folder, trying MediaStore", e);
            }
        }
        if (descriptor == null) {
            descriptor = resolver.openFileDescriptor(getUriFromSong(song), "rw");
        }
        if (descriptor == null) {
            throw new FileNotFoundException(song.data);
        }
        return AutoCloseAudioFile.create(descriptor, song.data);
    }

    /**
     * @return the document of a file in the folder granted through SAFGuideActivity, null when no folder is granted
     * or the file is not in it
     */
    @Nullable
    private static Uri documentInGrantedTree(@NonNull final Context context, @NonNull final String path) {
        if (!isSDCardAccessGranted(context)) {return null;}
        final Uri tree = Uri.parse(PreferenceUtil.getInstance().getSAFSDCardUri());
        if (!MusicFolderAccess.EXTERNAL_STORAGE_AUTHORITY.equals(tree.getAuthority())) {return null;}
        final String documentId = documentIdInTree(DocumentsContract.getTreeDocumentId(tree), path);
        return (documentId == null) ? null : DocumentsContract.buildDocumentUriUsingTree(tree, documentId);
    }

    /**
     * The document is named from the path ("<volume>:<path in the volume>", see MusicFolderAccess), not searched
     * by name like findDocument does for deleting: that search can stop at another file with the same name, and
     * the tags would be written into it.
     * @return the document identifier of the file at this path when it is in the tree, otherwise null
     */
    @Nullable
    static String documentIdInTree(@NonNull final String treeDocumentId, @NonNull final String path) {
        final String documentId = MusicFolderAccess.documentIdOf(path);
        return ((documentId != null) && MusicFolderAccess.isInside(treeDocumentId, documentId)) ? documentId : null;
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
