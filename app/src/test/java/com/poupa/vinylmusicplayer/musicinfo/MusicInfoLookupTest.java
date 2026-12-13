package com.poupa.vinylmusicplayer.musicinfo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.poupa.vinylmusicplayer.musicinfo.model.MusicBrainzModels;
import com.poupa.vinylmusicplayer.musicinfo.model.WikiModels;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

@RunWith(JUnit4.class)
public class MusicInfoLookupTest {
    private static MusicBrainzModels.Artist artist(final String id, final String name, final int score) {
        final MusicBrainzModels.Artist a = new MusicBrainzModels.Artist();
        a.id = id;
        a.name = name;
        a.score = score;
        return a;
    }

    private static MusicBrainzModels.ReleaseGroup album(final String id, final String title, final int score) {
        final MusicBrainzModels.ReleaseGroup rg = new MusicBrainzModels.ReleaseGroup();
        rg.id = id;
        rg.title = title;
        rg.score = score;
        return rg;
    }

    private static MusicBrainzModels.Relation relation(final String type, final String url) {
        final MusicBrainzModels.Relation r = new MusicBrainzModels.Relation();
        r.type = type;
        r.url = new MusicBrainzModels.Url();
        r.url.resource = url;
        return r;
    }

    private static WikiModels.Entities entities(final String id, final String... sitesAndTitles) {
        final WikiModels.Entity entity = new WikiModels.Entity();
        entity.sitelinks = new HashMap<>();
        for (int i = 0; i < sitesAndTitles.length; i += 2) {
            final WikiModels.Sitelink link = new WikiModels.Sitelink();
            link.site = sitesAndTitles[i];
            link.title = sitesAndTitles[i + 1];
            entity.sitelinks.put(link.site, link);
        }
        final WikiModels.Entities entities = new WikiModels.Entities();
        entities.entities = new HashMap<>();
        entities.entities.put(id, entity);
        return entities;
    }

    private static WikiModels.Summary summary(final String type, final String extract, final String page) {
        final WikiModels.Summary s = new WikiModels.Summary();
        s.type = type;
        s.extract = extract;
        if (page != null) {
            s.contentUrls = new WikiModels.ContentUrls();
            s.contentUrls.desktop = new WikiModels.PageUrl();
            s.contentUrls.desktop.page = page;
        }
        return s;
    }

    @Test
    public void queriesQuoteAndEscapeTheNames() {
        assertEquals("artist:\"Portishead\"", MusicInfoLookup.artistQuery(" Portishead "));
        assertEquals("artist:\"The \\\"Band\\\" \\\\ Co\"", MusicInfoLookup.artistQuery("The \"Band\" \\ Co"));
        assertEquals("releasegroup:\"Dummy\" AND artist:\"Portishead\"", MusicInfoLookup.releaseGroupQuery("Dummy", "Portishead"));
        assertEquals("releasegroup:\"Dummy\"", MusicInfoLookup.releaseGroupQuery("Dummy", "  "));
        // Lucene operators inside the phrase are plain text
        assertEquals("artist:\"AC/DC + friends: (live)\"", MusicInfoLookup.artistQuery("AC/DC + friends: (live)"));
    }

    @Test
    public void queriesSendComposedAccents() {
        // The library keeps names decomposed (NFD): "Für" as u + U+0308. MusicBrainz found nothing for it.
        final String decomposed = "Fu\u0308r Elise, WoO 59";
        assertEquals("recording:\"F\u00fcr Elise, WoO 59\" AND artist:\"Ludwig van Beethoven\"",
                MusicInfoLookup.recordingQuery(decomposed, "Ludwig van Beethoven"));
        assertEquals("artist:\"Fabrizio De Andr\u00e9\"", MusicInfoLookup.artistQuery("Fabrizio De Andre\u0301"));
        assertEquals("Perch\u00e9", MusicInfoLookup.composed("Perche\u0301"));
    }

    @Test
    public void namesAreComparedWithoutCaseAccentsAndExtraSpaces() {
        assertEquals("pinguini tattici nucleari", MusicInfoLookup.normalize("  Pinguini   Tattici NUCLEARI "));
        assertEquals("beyonce", MusicInfoLookup.normalize("Beyoncé"));
        assertEquals("guns n' roses", MusicInfoLookup.normalize("Guns N’ Roses"));
        assertEquals("", MusicInfoLookup.normalize(null));
    }

    @Test
    public void sameNameIsPreferredOverABetterScore() {
        final MusicBrainzModels.Artist other = artist("1", "Portishead Tribute", 100);
        final MusicBrainzModels.Artist ours = artist("2", "Portishead", 90);
        assertSame(ours, MusicInfoLookup.bestArtist(Arrays.asList(other, ours), "portishead"));
    }

    @Test
    public void anotherNameNeedsAVeryHighScore() {
        final MusicBrainzModels.Artist almost = artist("1", "Pinguini Tattici Nucleari (PTN)", MusicInfoLookup.MIN_SCORE);
        assertSame(almost, MusicInfoLookup.bestArtist(Collections.singletonList(almost), "Pinguini Tattici Nucleari"));
        final MusicBrainzModels.Artist weak = artist("1", "Something else", MusicInfoLookup.MIN_SCORE - 1);
        assertNull(MusicInfoLookup.bestArtist(Collections.singletonList(weak), "Pinguini Tattici Nucleari"));
    }

    @Test
    public void sameNameWithALowScoreIsNotTaken() {
        final MusicBrainzModels.Artist homonym = artist("1", "Negrita", MusicInfoLookup.MIN_SCORE_SAME_NAME - 1);
        assertNull(MusicInfoLookup.bestArtist(Collections.singletonList(homonym), "Negrita"));
    }

    @Test
    public void noResultsGiveNothing() {
        assertNull(MusicInfoLookup.bestArtist(null, "x"));
        assertNull(MusicInfoLookup.bestArtist(Collections.emptyList(), "x"));
        assertNull(MusicInfoLookup.bestArtist(Arrays.asList(null, artist(null, "x", 100)), "x"));
        assertNull(MusicInfoLookup.bestReleaseGroup(null, "x"));
    }

    @Test
    public void albumIsChosenByTitle() {
        final MusicBrainzModels.ReleaseGroup live = album("1", "Dummy (Live)", 100);
        final MusicBrainzModels.ReleaseGroup ours = album("2", "Dummy", 98);
        assertSame(ours, MusicInfoLookup.bestReleaseGroup(Arrays.asList(live, ours), "dummy"));
    }

    @Test
    public void wikidataItemIsReadFromItsLink() {
        assertEquals("Q191352", MusicInfoLookup.wikidataId("https://www.wikidata.org/wiki/Q191352"));
        assertEquals("Q911143", MusicInfoLookup.wikidataId(" https://www.wikidata.org/wiki/Q911143/ "));
        assertNull(MusicInfoLookup.wikidataId("https://en.wikipedia.org/wiki/Dummy_(album)"));
        assertNull(MusicInfoLookup.wikidataId(null));

        final List<MusicBrainzModels.Relation> relations = Arrays.asList(
                relation("discogs", "https://www.discogs.com/master/5542"),
                relation("wikidata", "https://www.wikidata.org/wiki/Q911143"));
        assertEquals("Q911143", MusicInfoLookup.wikidataIdFromRelations(relations));
        assertNull(MusicInfoLookup.wikidataIdFromRelations(Collections.singletonList(relation("discogs", "https://x"))));
        assertNull(MusicInfoLookup.wikidataIdFromRelations(null));
    }

    @Test
    public void pageInTheLanguageOfTheDeviceElseInEnglish() {
        final WikiModels.Entities both = entities("Q1", "itwiki", "Portishead (gruppo musicale)", "enwiki", "Portishead (band)");
        assertEquals(Arrays.asList("it", "Portishead (gruppo musicale)"), Arrays.asList(MusicInfoLookup.pickPage(both, "Q1", "it")));
        final WikiModels.Entities englishOnly = entities("Q1", "enwiki", "Portishead (band)");
        assertEquals(Arrays.asList("en", "Portishead (band)"), Arrays.asList(MusicInfoLookup.pickPage(englishOnly, "Q1", "it")));
        assertNull(MusicInfoLookup.pickPage(entities("Q1", "frwiki", "Portishead"), "Q1", "it"));
        assertNull(MusicInfoLookup.pickPage(both, "Q2", "it"));
        assertNull(MusicInfoLookup.pickPage(null, "Q1", "it"));
    }

    @Test
    public void urlsOfTheServices() {
        assertEquals("https://www.wikidata.org/w/api.php?action=wbgetentities&props=sitelinks&format=json&ids=Q191352&sitefilter=itwiki%7Cenwiki",
                MusicInfoLookup.wikidataSitelinksUrl("Q191352", "it"));
        assertEquals("https://it.wikipedia.org/api/rest_v1/page/summary/Portishead_%28gruppo_musicale%29",
                MusicInfoLookup.wikipediaSummaryUrl("it", "Portishead (gruppo musicale)"));
        assertEquals("https://en.wikipedia.org/api/rest_v1/page/summary/AC%2FDC",
                MusicInfoLookup.wikipediaSummaryUrl("en", "AC/DC"));
        assertEquals("https://coverartarchive.org/release-group/48140466-cff6-3222-bd55-63c27e43190d/front-1200",
                MusicInfoLookup.coverArtUrl("48140466-cff6-3222-bd55-63c27e43190d"));
    }

    @Test
    public void disambiguationAndEmptyPagesAreNotShown() {
        assertTrue(MusicInfoLookup.isUsable(summary("standard", "Text", null)));
        assertFalse(MusicInfoLookup.isUsable(summary("disambiguation", "Portishead may refer to", null)));
        assertFalse(MusicInfoLookup.isUsable(summary("standard", "  ", null)));
        assertFalse(MusicInfoLookup.isUsable(null));
    }

    @Test
    public void textIsEscapedAndCredited() {
        final String markdown = MusicInfoLookup.toMarkdown(
                summary("standard", "A *trip hop* band [1] from <Bristol> #1", "https://en.wikipedia.org/wiki/Portishead_(band)"),
                "Wikipedia");
        assertEquals("A \\*trip hop\\* band \\[1\\] from \\<Bristol\\> \\#1\n\n"
                + "[Wikipedia](https://en.wikipedia.org/wiki/Portishead_(band)) · CC BY-SA 4.0", markdown);
        assertEquals("Text\n\nWikipedia · CC BY-SA 4.0", MusicInfoLookup.toMarkdown(summary("standard", "Text", null), "Wikipedia"));
    }

    @Test
    public void languageOfWikipedia() {
        assertEquals("it", MusicInfoLookup.wikipediaLanguage("it"));
        assertEquals("pt", MusicInfoLookup.wikipediaLanguage("pt-BR"));
        assertEquals("he", MusicInfoLookup.wikipediaLanguage("iw"));
        assertEquals("id", MusicInfoLookup.wikipediaLanguage("in"));
        assertEquals("en", MusicInfoLookup.wikipediaLanguage(""));
        assertEquals("en", MusicInfoLookup.wikipediaLanguage(null));
        assertEquals("en", MusicInfoLookup.wikipediaLanguage("1x"));
    }
}
