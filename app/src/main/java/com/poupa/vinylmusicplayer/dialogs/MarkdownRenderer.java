package com.poupa.vinylmusicplayer.dialogs;

import androidx.annotation.NonNull;

import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

/**
 * Markdown of the changelog, the licences and the texts of Wikipedia, as HTML that the TextView of Android can show
 * (PB-048: commonmark-java in place of the abandoned Markwon).
 *
 * Android renders a subset of HTML: headings, paragraphs, lists, bold, italic and links. What it cannot show is
 * adapted here: images are dropped (none of these texts needs them, and Android would show a placeholder) and a
 * thematic break becomes a line of box characters.
 */
public final class MarkdownRenderer {
    private MarkdownRenderer() {}

    private static final Parser PARSER = Parser.builder().build();
    private static final HtmlRenderer RENDERER = HtmlRenderer.builder().build();

    /** @return the HTML of a Markdown text */
    @NonNull
    public static String toHtml(@NonNull final String markdown) {
        final Node document = PARSER.parse(shortenPullRequestLinks(markdown));
        return RENDERER.render(document)
                .replaceAll("<img[^>]*>", "")
                .replace("<hr />", "<p>────────────</p>");
    }

    /** Links to the pull requests of Vinyl, in the history of the changelog, shown as "PR #n" */
    @NonNull
    static String shortenPullRequestLinks(@NonNull final String markdown) {
        return markdown
                .replaceAll("(https://github.com/AdrienPoupa/VinylMusicPlayer/pull/)([0-9]+)", "[PR #$2]($1$2)")
                .replaceAll("(https://github.com/VinylMusicPlayer/VinylMusicPlayer/pull/)([0-9]+)", "[PR #$2]($1$2)");
    }
}
