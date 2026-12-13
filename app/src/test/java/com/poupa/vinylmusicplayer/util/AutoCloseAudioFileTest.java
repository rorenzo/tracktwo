// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assume.assumeFalse;

import android.os.ParcelFileDescriptor;

import org.junit.Test;

import java.io.File;
import java.util.HashMap;

/**
 * A TagLib whose native library cannot be loaded leaves no descriptor open (PB-048): every call is answered as an
 * unreadable file, before any duplicate is made. On the JVM of the unit tests the library (built for Android) is
 * not loadable, the same failure as on a device without it.
 */
public class AutoCloseAudioFileTest {
    /** Fails the test when duplicated: the duplicate would go to a TagLib that never takes it, and stay open */
    private static ParcelFileDescriptor notToDuplicate() {
        // The android.jar of the unit tests answers default values, so this descriptor stands for an open one
        return new ParcelFileDescriptor((ParcelFileDescriptor) null) {
            @Override
            public ParcelFileDescriptor dup() {
                throw new AssertionError("descriptor duplicated for a TagLib that cannot be loaded");
            }
        };
    }

    private static boolean nativeTagLibOnLibraryPath() {
        final String libraryPath = System.getProperty("java.library.path", "");
        for (final String folder : libraryPath.split(File.pathSeparator)) {
            if (!folder.isEmpty() && new File(folder, System.mapLibraryName("taglib")).exists()) {return true;}
        }
        return false;
    }

    @Test
    public void noDuplicateWhenTagLibCannotBeLoaded() {
        assumeFalse("a native taglib library is on the library path of this JVM", nativeTagLibOnLibraryPath());
        try (AutoCloseAudioFile audio = AutoCloseAudioFile.create(notToDuplicate(), "/storage/1234-ABCD/Music/01.mp3")) {
            // Twice: the first call fails loading the library, the next ones find the binding not initialised
            assertNull(audio.get());
            assertNull(audio.getFrontCover());
            assertNull(audio.getFrontCover());
            assertNull(audio.getAudioHeader());
            assertFalse(audio.save(new HashMap<>()));
            assertFalse(audio.saveFrontCover(null));
            assertNull(audio.get());
        }
    }
}
