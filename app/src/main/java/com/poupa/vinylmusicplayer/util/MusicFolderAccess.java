package com.poupa.vinylmusicplayer.util;

import android.content.ContentResolver;
import android.content.Context;
import android.content.UriPermission;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Images in the folder of an album read through the music folder granted by the user (PB-049, DEC-017).
 *
 * From Android 13 the app has no permission on images (PB-016), so cover.jpg next to the songs is invisible to
 * java.io.File. The user grants once a folder with the system folder picker; the documents under it are then
 * readable by their document identifier, which for the external storage provider is "<volume>:<relative path>"
 * ("primary" for the internal shared storage, the volume UUID for an SD card). No listing of the folders: the
 * identifier is built from the path of the song, so a cover costs one open() per candidate name.
 */
public final class MusicFolderAccess {
    private MusicFolderAccess() {}

    private static final String EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents";
    // The shared storage of the current user: /storage/emulated/<user>/ (0 for the main user, 10… for profiles)
    private static final Pattern PRIMARY_ROOT = Pattern.compile("^/storage/emulated/\\d+/");
    private static final String STORAGE_ROOT = "/storage/";

    /**
     * @return the document identifier of a file of the shared storage, e.g. "primary:Music/A/cover.jpg" for
     * /storage/emulated/0/Music/A/cover.jpg or "1234-ABCD:Music/cover.jpg" for /storage/1234-ABCD/Music/cover.jpg;
     * null for a path elsewhere
     */
    @Nullable
    static String documentIdOf(@NonNull final String absolutePath) {
        final Matcher primary = PRIMARY_ROOT.matcher(absolutePath);
        if (primary.find()) {
            return "primary:" + absolutePath.substring(primary.end());
        }
        if (absolutePath.startsWith(STORAGE_ROOT)) {
            final String rest = absolutePath.substring(STORAGE_ROOT.length());
            final int slash = rest.indexOf('/');
            if (slash <= 0) {return null;}
            final String volume = rest.substring(0, slash);
            // /storage/self and /storage/emulated are not volumes of the provider
            if (volume.equals("self") || volume.equals("emulated")) {return null;}
            return volume + ":" + rest.substring(slash + 1);
        }
        return null;
    }

    /** @return whether a document identifier is the granted folder itself or below it */
    static boolean isInside(@NonNull final String treeDocumentId, @NonNull final String documentId) {
        if (documentId.equals(treeDocumentId)) {return true;}
        // The root of a volume is "primary:", its children "primary:Music"; a folder is "primary:Music", its
        // children "primary:Music/A"
        final String prefix = treeDocumentId.endsWith(":") ? treeDocumentId : treeDocumentId + "/";
        return documentId.startsWith(prefix);
    }

    /** @return the granted music folder, if the user chose one and the grant is still valid */
    @Nullable
    public static Uri grantedTree(@NonNull final Context context) {
        final String saved = PreferenceUtil.getInstance().getMusicFolderUri();
        if (TextUtils.isEmpty(saved)) {return null;}
        for (final UriPermission permission : context.getContentResolver().getPersistedUriPermissions()) {
            if (permission.isReadPermission() && permission.getUri().toString().equals(saved)) {
                return permission.getUri();
            }
        }
        return null; // revoked by the user, or the app data was restored on another phone
    }

    /**
     * @return a stream on the file with the given name in the same folder as the audio file, read through the
     * granted music folder; null if no folder is granted, the file is outside it or does not exist
     */
    @Nullable
    public static InputStream openSibling(@NonNull final Context context, @NonNull final File audioFile,
                                          @NonNull final String name) {
        final Uri tree = grantedTree(context);
        final File parent = audioFile.getAbsoluteFile().getParentFile();
        if ((tree == null) || (parent == null) || !EXTERNAL_STORAGE_AUTHORITY.equals(tree.getAuthority())) {return null;}
        final String documentId = documentIdOf(new File(parent, name).getPath());
        if ((documentId == null) || !isInside(DocumentsContract.getTreeDocumentId(tree), documentId)) {return null;}
        final ContentResolver resolver = context.getContentResolver();
        try {
            return resolver.openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree, documentId));
        } catch (final FileNotFoundException | SecurityException | IllegalArgumentException ignored) {
            return null; // no file with this name: the caller tries the next one
        }
    }
}
