// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.dialogs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The colour typed in the colour chooser (PB-048): Done gives it only when it is a colour */
public class ColorChooserDialogTest {
    @Test
    public void aColourIsSixHexDigitsWithOrWithoutTheHash() {
        assertEquals(Integer.valueOf(0xFF12AB34), ColorChooserDialog.parseHex("#12ab34"));
        assertEquals(Integer.valueOf(0xFF12AB34), ColorChooserDialog.parseHex(" 12AB34 "));
        assertNull(ColorChooserDialog.parseHex("#12AB3"));
        assertNull(ColorChooserDialog.parseHex("#12AB3G"));
        assertNull(ColorChooserDialog.parseHex("#FF12AB34")); // no alpha: colours are opaque
        assertNull(ColorChooserDialog.parseHex(""));
    }

    @Test
    public void doneIsRefusedOnlyForAnInvalidCustomColour() {
        assertFalse(ColorChooserDialog.canAccept(true, "#12AB3"));
        assertFalse(ColorChooserDialog.canAccept(true, ""));
        assertTrue(ColorChooserDialog.canAccept(true, "#12AB34"));
        // On the palette the text field is hidden: what it holds does not matter
        assertTrue(ColorChooserDialog.canAccept(false, "#12AB3"));
    }
}
