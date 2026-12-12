package com.poupa.vinylmusicplayer.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Document identifiers of the music folder granted by the user (PB-049) */
public class MusicFolderAccessTest {
    @Test
    public void internalStorageIsThePrimaryVolume() {
        assertEquals("primary:Music/Album/cover.jpg", MusicFolderAccess.documentIdOf("/storage/emulated/0/Music/Album/cover.jpg"));
        assertEquals("primary:Music/cover.jpg", MusicFolderAccess.documentIdOf("/storage/emulated/10/Music/cover.jpg"));
    }

    @Test
    public void sdCardIsItsVolume() {
        assertEquals("1234-ABCD:Musica/A/folder.png", MusicFolderAccess.documentIdOf("/storage/1234-ABCD/Musica/A/folder.png"));
    }

    @Test
    public void pathsOutsideTheSharedStorageHaveNoDocument() {
        assertNull(MusicFolderAccess.documentIdOf("/data/user/0/com.smallsnap.tracktwo/cover.jpg"));
        assertNull(MusicFolderAccess.documentIdOf("/storage/self/primary/Music/cover.jpg"));
        assertNull(MusicFolderAccess.documentIdOf("/storage/emulated/cover.jpg"));
    }

    @Test
    public void onlyDocumentsBelowTheGrantedFolderAreRead() {
        assertTrue(MusicFolderAccess.isInside("primary:Music", "primary:Music/A/cover.jpg"));
        assertTrue(MusicFolderAccess.isInside("primary:", "primary:Music/A/cover.jpg"));
        assertTrue(MusicFolderAccess.isInside("primary:Music", "primary:Music"));
        // A sibling folder with the same prefix is not inside
        assertFalse(MusicFolderAccess.isInside("primary:Music", "primary:Musica/cover.jpg"));
        assertFalse(MusicFolderAccess.isInside("primary:Music", "1234-ABCD:Music/cover.jpg"));
    }
}
