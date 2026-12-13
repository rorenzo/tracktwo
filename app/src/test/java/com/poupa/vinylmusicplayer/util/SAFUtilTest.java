// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Tags of a file on an SD card written through the folder granted in SAFGuideActivity, up to Android 10 (PB-048, PB-017) */
public class SAFUtilTest {
    @Test
    public void fileInTheGrantedFolderIsNamedFromItsPath() {
        assertEquals("1234-ABCD:Music/Album/01.mp3", SAFUtil.documentIdInTree("1234-ABCD:", "/storage/1234-ABCD/Music/Album/01.mp3"));
        assertEquals("1234-ABCD:Music/Album/01.mp3", SAFUtil.documentIdInTree("1234-ABCD:Music", "/storage/1234-ABCD/Music/Album/01.mp3"));
    }

    @Test
    public void fileWithTheSameNameInAnotherFolderIsAnotherDocument() {
        // The search by name used for deleting could stop at the first of these: the tags would go to the wrong file
        assertEquals("1234-ABCD:Album/01.mp3", SAFUtil.documentIdInTree("1234-ABCD:", "/storage/1234-ABCD/Album/01.mp3"));
        assertEquals("1234-ABCD:Music/Artist/Album/01.mp3", SAFUtil.documentIdInTree("1234-ABCD:", "/storage/1234-ABCD/Music/Artist/Album/01.mp3"));
    }

    @Test
    public void fileOutsideTheGrantedFolderHasNoDocument() {
        // Another SD card, the internal storage, a sibling folder with the same prefix, a private path: MediaStore
        // is the route left
        assertNull(SAFUtil.documentIdInTree("1234-ABCD:", "/storage/5678-EF01/Music/01.mp3"));
        assertNull(SAFUtil.documentIdInTree("1234-ABCD:", "/storage/emulated/0/Music/01.mp3"));
        assertNull(SAFUtil.documentIdInTree("1234-ABCD:Music", "/storage/1234-ABCD/Musica/01.mp3"));
        assertNull(SAFUtil.documentIdInTree("1234-ABCD:", "/data/user/0/com.example/01.mp3"));
    }
}
