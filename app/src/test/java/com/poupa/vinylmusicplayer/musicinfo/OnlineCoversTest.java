package com.poupa.vinylmusicplayer.musicinfo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

/** Keys of the downloaded covers (PB-043): one file per album, whatever the spelling of the names */
public class OnlineCoversTest {
    @Test
    public void spellingsTheLookupTakesAsEqualShareTheFile() {
        final String key = OnlineCovers.key("Fuori dall'hype", "Pinguini Tattici Nucleari");
        assertEquals(key, OnlineCovers.key("  fuori  dall’hype ", "PINGUINI TATTICI NUCLEARI"));
        assertEquals(40, key.length());
    }

    @Test
    public void differentAlbumsOrArtistsHaveDifferentFiles() {
        assertNotEquals(OnlineCovers.key("Ahia!", "Pinguini Tattici Nucleari"), OnlineCovers.key("Ahia", "Pinguini Tattici Nucleari"));
        // The separator keeps "A" + "BC" apart from "AB" + "C"
        assertNotEquals(OnlineCovers.key("BC", "A"), OnlineCovers.key("C", "AB"));
    }
}
