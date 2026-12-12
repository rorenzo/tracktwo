package com.poupa.vinylmusicplayer.musicinfo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.google.gson.Gson;
import com.poupa.vinylmusicplayer.musicinfo.model.CommonsModels;
import com.poupa.vinylmusicplayer.musicinfo.model.WikiModels;

import org.junit.Test;

/** Artist images from Wikidata (P18) and Wikimedia Commons, with their credit (PB-045) */
public class ArtistImageLookupTest {
    private static final Gson GSON = new Gson();

    @Test
    public void theFirstImageStatementGivesTheFile() {
        final WikiModels.Claims claims = GSON.fromJson("{\"claims\":{\"P18\":[{\"mainsnak\":{\"datavalue\":{\"value\":\"Pinguini Tattici Nucleari 2019.jpg\",\"type\":\"string\"}}},"
                + "{\"mainsnak\":{\"datavalue\":{\"value\":\"Other.jpg\"}}}]}}", WikiModels.Claims.class);
        assertEquals("Pinguini Tattici Nucleari 2019.jpg", MusicInfoLookup.imageFileName(claims));
    }

    @Test
    public void noImageStatementGivesNothing() {
        assertNull(MusicInfoLookup.imageFileName(GSON.fromJson("{\"claims\":{}}", WikiModels.Claims.class)));
        assertNull(MusicInfoLookup.imageFileName(GSON.fromJson("{\"claims\":{\"P18\":[{\"mainsnak\":{\"snaktype\":\"novalue\"}}]}}", WikiModels.Claims.class)));
        assertNull(MusicInfoLookup.imageFileName(null));
    }

    @Test
    public void commonsGivesThumbnailAuthorAndLicence() {
        final CommonsModels.Query answer = GSON.fromJson("{\"query\":{\"pages\":[{\"title\":\"File:A.jpg\",\"imageinfo\":[{"
                + "\"thumburl\":\"https://upload.wikimedia.org/thumb/A.jpg/1000px-A.jpg\",\"url\":\"https://upload.wikimedia.org/A.jpg\","
                + "\"descriptionurl\":\"https://commons.wikimedia.org/wiki/File:A.jpg\",\"extmetadata\":{"
                + "\"Artist\":{\"value\":\"<a href=\\\"//commons.wikimedia.org/wiki/User:Someone\\\">Some&nbsp;One</a> &amp; Co\"},"
                + "\"LicenseShortName\":{\"value\":\"CC BY-SA 4.0\"}}}]}]}}", CommonsModels.Query.class);
        final ArtistImageInfo image = MusicInfoLookup.artistImage(answer);
        assertEquals("https://upload.wikimedia.org/thumb/A.jpg/1000px-A.jpg", image.url);
        assertEquals("Some One & Co", image.author);
        assertEquals("CC BY-SA 4.0", image.license);
        assertEquals("*Immagine: Some One & Co, CC BY-SA 4.0, [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:A.jpg)*",
                MusicInfoLookup.imageCredit(image, "Immagine:"));
    }

    @Test
    public void aMissingFileGivesNothing() {
        assertNull(MusicInfoLookup.artistImage(GSON.fromJson("{\"query\":{\"pages\":[{\"title\":\"File:B.jpg\",\"missing\":true}]}}", CommonsModels.Query.class)));
        assertNull(MusicInfoLookup.artistImage(null));
    }

    @Test
    public void withoutAuthorTheCreditNamesTheSource() {
        final ArtistImageInfo image = new ArtistImageInfo("https://x/y.jpg", null, null, null);
        assertEquals("*Image: Wikimedia Commons*", MusicInfoLookup.imageCredit(image, "Image:"));
    }
}
