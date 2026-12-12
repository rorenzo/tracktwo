package com.poupa.vinylmusicplayer.dialogs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Markdown shown in the dialogs (changelog, licences, Wikipedia), PB-048 */
public class MarkdownRendererTest {
    @Test
    public void headingsListsLinksAndEmphasis() {
        final String html = MarkdownRenderer.toHtml("# Changelog\n\n* **New** [site](https://x.org)\n* *italic*\n");
        assertTrue(html, html.contains("<h1>Changelog</h1>"));
        assertTrue(html, html.contains("<li><strong>New</strong> <a href=\"https://x.org\">site</a></li>"));
        assertTrue(html, html.contains("<em>italic</em>"));
    }

    @Test
    public void imagesAreDroppedAndBreaksAreLines() {
        final String html = MarkdownRenderer.toHtml("A ![cover](https://x.org/a.png) B\n\n---\n");
        assertFalse(html, html.contains("<img"));
        assertTrue(html, html.contains("─"));
    }

    @Test
    public void pullRequestsOfVinylAreShortened() {
        assertEquals("by @x in [PR #946](https://github.com/VinylMusicPlayer/VinylMusicPlayer/pull/946)",
                MarkdownRenderer.shortenPullRequestLinks("by @x in https://github.com/VinylMusicPlayer/VinylMusicPlayer/pull/946"));
    }

    @Test
    public void escapedMarkdownOfWikipediaStaysText() {
        final String html = MarkdownRenderer.toHtml("Rock \\*band\\* *Source: [Wikipedia](https://it.wikipedia.org/wiki/X), CC BY-SA 4.0*");
        assertTrue(html, html.contains("Rock *band*"));
        assertTrue(html, html.contains("<a href=\"https://it.wikipedia.org/wiki/X\">Wikipedia</a>"));
    }
}
