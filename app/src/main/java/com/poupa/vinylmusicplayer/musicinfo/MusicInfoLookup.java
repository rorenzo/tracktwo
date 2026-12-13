package com.poupa.vinylmusicplayer.musicinfo;

// SPEC-INFO-01: the choices of the online services, as pure functions tested by unit tests

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonElement;
import com.poupa.vinylmusicplayer.musicinfo.model.CommonsModels;
import com.poupa.vinylmusicplayer.musicinfo.model.LrclibModels;
import com.poupa.vinylmusicplayer.musicinfo.model.MusicBrainzModels;
import com.poupa.vinylmusicplayer.musicinfo.model.WikiModels;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Decisions of the lookup of artist and album information (PB-030): which MusicBrainz result is ours,
 * which Wikidata item and Wikipedia page to read, and how the text is shown.
 *
 * Path: names of the library -> MusicBrainz identifier -> Wikidata item (from ListenBrainz for an artist,
 * from MusicBrainz for an album) -> Wikipedia summary in the language of the device, or in English.
 * Album covers come from the Cover Art Archive, by MusicBrainz release group.
 *
 * Pure logic without Android dependency, so that it can be unit tested.
 */
final class MusicInfoLookup {
    private MusicInfoLookup() {}

    /**
     * Minimum score of a MusicBrainz search result (0..100) to be taken when its name is not exactly ours.
     * Results with the same name (ignoring case, accents and spacing) are taken from {@link #MIN_SCORE_SAME_NAME}.
     */
    static final int MIN_SCORE = 95;
    static final int MIN_SCORE_SAME_NAME = 80;

    /** How many results to ask for: enough to find ours among homonyms, few enough to stay light */
    static final int SEARCH_LIMIT = 5;

    static final String FALLBACK_LANGUAGE = "en";

    /** A song has many recordings (live, remasters, compilations): more results than for an artist */
    static final int RECORDING_SEARCH_LIMIT = 25;

    private static final Pattern WIKIDATA_ID = Pattern.compile("/(Q[0-9]+)/?$");

    /** @return the Lucene query matching an artist name exactly (MusicBrainz search syntax) */
    @NonNull
    static String artistQuery(@NonNull final String artistName) {
        return "artist:\"" + escapePhrase(artistName) + "\"";
    }

    /** @return the Lucene query matching an album of an artist */
    @NonNull
    static String releaseGroupQuery(@NonNull final String albumTitle, @NonNull final String artistName) {
        final String album = "releasegroup:\"" + escapePhrase(albumTitle) + "\"";
        return artistName.trim().isEmpty() ? album : album + " AND artist:\"" + escapePhrase(artistName) + "\"";
    }

    /** @return the Lucene query matching a recording of an artist */
    @NonNull
    static String recordingQuery(@NonNull final String title, @NonNull final String artistName) {
        return "recording:\"" + escapePhrase(title) + "\" AND artist:\"" + escapePhrase(artistName) + "\"";
    }

    /** Inside a quoted Lucene phrase, only the backslash and the quote are special */
    @NonNull
    static String escapePhrase(@NonNull final String text) {
        return composed(text).trim().replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /**
     * @return the text with its accents composed (NFC), as the services index it. The library keeps names
     * decomposed (NFD, Discography.addSong): sent as they are, "Für" became "u" followed by a combining diaeresis
     * and MusicBrainz and LRCLIB found nothing for any name with an accent.
     */
    @NonNull
    static String composed(@NonNull final String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFC);
    }

    /** @return the name in a form where case, accents, punctuation spacing and repeated spaces do not count */
    @NonNull
    static String normalize(@Nullable final String name) {
        if (name == null) {return "";}
        final String decomposed = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return decomposed.toLowerCase(Locale.ROOT).replace('’', '\'').replaceAll("\\s+", " ").trim();
    }

    /** @return the artist of the search results that is ours, or null if none is reliable enough */
    @Nullable
    static MusicBrainzModels.Artist bestArtist(@Nullable final List<MusicBrainzModels.Artist> results, @NonNull final String artistName) {
        if (results == null) {return null;}
        final String wanted = normalize(artistName);
        MusicBrainzModels.Artist best = null;
        for (final MusicBrainzModels.Artist candidate : results) {
            if ((candidate == null) || (candidate.id == null)) {continue;}
            final boolean sameName = normalize(candidate.name).equals(wanted);
            if (!isGoodEnough(candidate.score, sameName)) {continue;}
            // Results are sorted by score: the first one with the same name wins over a better scored other name
            if (sameName) {return candidate;}
            if (best == null) {best = candidate;}
        }
        return best;
    }

    /** @return the album of the search results that is ours, or null if none is reliable enough */
    @Nullable
    static MusicBrainzModels.ReleaseGroup bestReleaseGroup(@Nullable final List<MusicBrainzModels.ReleaseGroup> results,
                                                          @NonNull final String albumTitle) {
        if (results == null) {return null;}
        final String wanted = normalize(albumTitle);
        MusicBrainzModels.ReleaseGroup best = null;
        for (final MusicBrainzModels.ReleaseGroup candidate : results) {
            if ((candidate == null) || (candidate.id == null)) {continue;}
            final boolean sameTitle = normalize(candidate.title).equals(wanted);
            if (!isGoodEnough(candidate.score, sameTitle)) {continue;}
            if (sameTitle) {return candidate;}
            if (best == null) {best = candidate;}
        }
        return best;
    }

    private static boolean isGoodEnough(final int score, final boolean sameName) {
        return score >= (sameName ? MIN_SCORE_SAME_NAME : MIN_SCORE);
    }

    /** @return the Wikidata item (e.g. Q191352) among MusicBrainz relations, or null */
    @Nullable
    static String wikidataIdFromRelations(@Nullable final List<MusicBrainzModels.Relation> relations) {
        if (relations == null) {return null;}
        for (final MusicBrainzModels.Relation relation : relations) {
            if ((relation != null) && "wikidata".equals(relation.type) && (relation.url != null)) {
                final String id = wikidataId(relation.url.resource);
                if (id != null) {return id;}
            }
        }
        return null;
    }

    /** @return the Wikidata item of a link such as https://www.wikidata.org/wiki/Q191352, or null */
    @Nullable
    static String wikidataId(@Nullable final String url) {
        if (url == null) {return null;}
        final Matcher matcher = WIKIDATA_ID.matcher(url.trim());
        return matcher.find() ? matcher.group(1) : null;
    }

    /** @return the URL giving the Wikipedia pages of a Wikidata item in the wanted language and in English */
    @NonNull
    static String wikidataSitelinksUrl(@NonNull final String wikidataId, @NonNull final String language) {
        return "https://www.wikidata.org/w/api.php?action=wbgetentities&props=sitelinks&format=json"
                + "&ids=" + encode(wikidataId)
                + "&sitefilter=" + encode(siteOf(language) + "|" + siteOf(FALLBACK_LANGUAGE));
    }

    /**
     * @return the language and the title of the Wikipedia page to read: in the wanted language if the item has
     * one, in English otherwise; null if none
     */
    @Nullable
    static String[] pickPage(@Nullable final WikiModels.Entities entities, @NonNull final String wikidataId,
                             @NonNull final String language) {
        if ((entities == null) || (entities.entities == null)) {return null;}
        final WikiModels.Entity entity = entities.entities.get(wikidataId);
        if ((entity == null) || (entity.sitelinks == null)) {return null;}
        final Map<String, WikiModels.Sitelink> sitelinks = entity.sitelinks;
        for (final String lang : new String[]{language, FALLBACK_LANGUAGE}) {
            final WikiModels.Sitelink link = sitelinks.get(siteOf(lang));
            if ((link != null) && (link.title != null) && !link.title.isEmpty()) {
                return new String[]{lang, link.title};
            }
        }
        return null;
    }

    /** @return the URL of the summary of a Wikipedia page */
    @NonNull
    static String wikipediaSummaryUrl(@NonNull final String language, @NonNull final String title) {
        // The REST API takes the title of the page with underscores, percent-encoded as a path segment
        final String path = encode(title.replace(' ', '_')).replace("+", "%20");
        return "https://" + language + ".wikipedia.org/api/rest_v1/page/summary/" + path;
    }

    /** @return whether a summary is an article worth showing (not a disambiguation page, not empty) */
    static boolean isUsable(@Nullable final WikiModels.Summary summary) {
        return (summary != null) && !"disambiguation".equals(summary.type)
                && (summary.extract != null) && !summary.extract.trim().isEmpty();
    }

    /**
     * @return the text shown in the information dialog: the summary of Wikipedia, as Markdown, followed by its
     * source and licence, as required by the reuse of Wikipedia texts (CC BY-SA)
     */
    @NonNull
    static String toMarkdown(@NonNull final WikiModels.Summary summary, @NonNull final String sourceLabel) {
        final StringBuilder text = new StringBuilder(escapeMarkdown(summary.extract.trim()));
        final String page = ((summary.contentUrls != null) && (summary.contentUrls.desktop != null))
                ? summary.contentUrls.desktop.page : null;
        text.append("\n\n");
        if (page != null) {
            text.append('[').append(escapeMarkdown(sourceLabel)).append("](").append(page).append(')');
        } else {
            text.append(escapeMarkdown(sourceLabel));
        }
        text.append(" · CC BY-SA 4.0");
        return text.toString();
    }

    /** The plain text of Wikipedia must not be taken for Markdown (emphasis, links, headings, HTML) */
    @NonNull
    static String escapeMarkdown(@NonNull final String text) {
        final StringBuilder escaped = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); ++i) {
            final char c = text.charAt(i);
            if ("\\`*_{}[]<>#|~".indexOf(c) >= 0) {escaped.append('\\');}
            escaped.append(c);
        }
        return escaped.toString();
    }

    /** @return the URL of the front cover of a release group in the Cover Art Archive, at most 1200 px */
    @NonNull
    static String coverArtUrl(@NonNull final String releaseGroupMbid) {
        return "https://coverartarchive.org/release-group/" + encode(releaseGroupMbid) + "/front-1200";
    }

    /** @return the language code to use with Wikipedia, e.g. "it" from "it" or "it-IT"; English if unknown */
    @NonNull
    static String wikipediaLanguage(@Nullable final String language) {
        if ((language == null) || language.trim().isEmpty()) {return FALLBACK_LANGUAGE;}
        final String lang = language.trim().toLowerCase(Locale.ROOT).split("[-_]")[0];
        // Codes renamed by Java (legacy codes) and their Wikipedia
        switch (lang) {
            case "iw": return "he";
            case "in": return "id";
            case "ji": return "yi";
            default: return lang.matches("[a-z]{2,3}") ? lang : FALLBACK_LANGUAGE;
        }
    }

    @NonNull
    private static String siteOf(@NonNull final String language) {
        return language + "wiki";
    }

    @NonNull
    private static String encode(@NonNull final String text) {
        // Not the Charset overload: it exists only from Android 13
        try {
            return URLEncoder.encode(text, "UTF-8");
        } catch (final UnsupportedEncodingException e) {
            throw new IllegalStateException(e); // UTF-8 is always supported
        }
    }

    /** Width of the artist images asked to Commons, in pixels: enough for the header of the artist page */
    static final int ARTIST_IMAGE_WIDTH = 1000;

    /** @return the name of the file of the first image statement (P18) of a Wikidata item, null if none */
    @Nullable
    static String imageFileName(@Nullable final WikiModels.Claims claims) {
        if ((claims == null) || (claims.claims == null)) {return null;}
        final List<WikiModels.Claim> images = claims.claims.get("P18");
        if (images == null) {return null;}
        for (final WikiModels.Claim claim : images) {
            if ((claim.mainsnak == null) || (claim.mainsnak.datavalue == null)) {continue;}
            final JsonElement value = claim.mainsnak.datavalue.value;
            if ((value != null) && value.isJsonPrimitive() && !value.getAsString().trim().isEmpty()) {
                return value.getAsString().trim();
            }
        }
        return null;
    }

    /** @return the image, its author and its licence from the answer of Commons; null if the file is missing */
    @Nullable
    static ArtistImageInfo artistImage(@Nullable final CommonsModels.Query answer) {
        if ((answer == null) || (answer.query == null) || (answer.query.pages == null)) {return null;}
        for (final CommonsModels.Page page : answer.query.pages) {
            if (page.missing || (page.imageinfo == null) || page.imageinfo.isEmpty()) {continue;}
            final CommonsModels.ImageInfo info = page.imageinfo.get(0);
            final String url = ((info.thumburl != null) && !info.thumburl.isEmpty()) ? info.thumburl : info.url;
            if ((url == null) || url.isEmpty()) {continue;}
            return new ArtistImageInfo(url, metadata(info, "Artist"), metadata(info, "LicenseShortName"), info.descriptionurl);
        }
        return null;
    }

    @Nullable
    private static String metadata(@NonNull final CommonsModels.ImageInfo info, @NonNull final String name) {
        if ((info.extmetadata == null) || (info.extmetadata.get(name) == null)) {return null;}
        final String text = plainText(info.extmetadata.get(name).value);
        return text.isEmpty() ? null : text;
    }

    private static final Pattern HTML_TAG = Pattern.compile("<[^>]*>");

    /** @return the text of a short piece of HTML (the author of a Commons file is often a link): tags removed, entities decoded */
    @NonNull
    static String plainText(@Nullable final String html) {
        if (html == null) {return "";}
        final String text = HTML_TAG.matcher(html).replaceAll("")
                .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&#39;", "'").replace("&#039;", "'")
                .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
        return text.replaceAll("\\s+", " ").trim();
    }

    /** @return the credit of an artist image as Markdown, shown under the biography */
    @NonNull
    static String imageCredit(@NonNull final ArtistImageInfo image, @NonNull final String label) {
        final List<String> parts = new ArrayList<>(3);
        if (image.author != null) {parts.add(escapeMarkdown(image.author));}
        if (image.license != null) {parts.add(escapeMarkdown(image.license));}
        parts.add((image.pageUrl != null) ? "[Wikimedia Commons](" + image.pageUrl + ")" : "Wikimedia Commons");
        return "*" + escapeMarkdown(label) + " " + String.join(", ", parts) + "*";
    }

    /** LRCLIB result accepted by a search when its duration is within this many seconds of the song */
    static final double LYRICS_DURATION_TOLERANCE_S = 3.0;

    /**
     * @return among the results of a search, the one closest in duration to the song (within 3 s), a synchronized
     * text winning a tie; null if none is close enough or has a text. A result marked instrumental counts as a match
     */
    @Nullable
    static LrclibModels.Lyrics chooseLyrics(@Nullable final List<LrclibModels.Lyrics> results, final int durationSeconds) {
        if (results == null) {return null;}
        LrclibModels.Lyrics best = null;
        double bestGap = Double.MAX_VALUE;
        for (final LrclibModels.Lyrics result : results) {
            if (!result.instrumental && (lyricsText(result) == null)) {continue;}
            final double gap = Math.abs(result.duration - durationSeconds);
            if (gap > LYRICS_DURATION_TOLERANCE_S) {continue;}
            final boolean better = (gap < bestGap)
                    || ((gap == bestGap) && (best != null) && !hasText(best.syncedLyrics) && hasText(result.syncedLyrics));
            if (better) {
                best = result;
                bestGap = gap;
            }
        }
        return best;
    }

    /** @return the text to show: synchronized (LRC) first, then plain; null for an instrumental or empty result */
    @Nullable
    static String lyricsText(@Nullable final LrclibModels.Lyrics lyrics) {
        if ((lyrics == null) || lyrics.instrumental) {return null;}
        if (hasText(lyrics.syncedLyrics)) {return lyrics.syncedLyrics;}
        return hasText(lyrics.plainLyrics) ? lyrics.plainLyrics : null;
    }

    private static boolean hasText(@Nullable final String text) {
        return (text != null) && !text.trim().isEmpty();
    }

    /** A recording matches a song only within this difference of duration, when both are known */
    static final long RECORDING_DURATION_TOLERANCE_MS = 5000;

    /**
     * @return the recording of the song among the search results: same title and same artist (one of the credited
     * ones) once normalized, and duration within 5 s when both are known; the closest duration wins, then the
     * score. Null if none matches
     */
    @Nullable
    static MusicBrainzModels.Recording bestRecording(@Nullable final List<MusicBrainzModels.Recording> results,
                                                     @NonNull final String title, @NonNull final String artistName,
                                                     final long durationMs) {
        if (results == null) {return null;}
        final String wantedTitle = normalize(title);
        final String wantedArtist = normalize(artistName);
        MusicBrainzModels.Recording best = null;
        long bestGap = Long.MAX_VALUE;
        for (final MusicBrainzModels.Recording recording : results) {
            if (!wantedTitle.equals(normalize(recording.title)) || !creditsArtist(recording, wantedArtist)) {continue;}
            long gap = 0;
            if ((recording.length != null) && (durationMs > 0)) {
                gap = Math.abs(recording.length - durationMs);
                if (gap > RECORDING_DURATION_TOLERANCE_MS) {continue;}
            }
            if ((best == null) || (gap < bestGap) || ((gap == bestGap) && (recording.score > best.score))) {
                best = recording;
                bestGap = gap;
            }
        }
        return best;
    }

    private static boolean creditsArtist(@NonNull final MusicBrainzModels.Recording recording, @NonNull final String wantedArtist) {
        if (recording.artistCredit == null) {return false;}
        for (final MusicBrainzModels.ArtistCredit credit : recording.artistCredit) {
            if (wantedArtist.equals(normalize(credit.name))
                    || ((credit.artist != null) && wantedArtist.equals(normalize(credit.artist.name)))) {
                return true;
            }
        }
        return false;
    }

    /** Genres shown at most */
    static final int MAX_GENRES = 5;

    /** @return the information to show from a recording read with its artist and work relations */
    @NonNull
    static TrackInfo trackInfo(@NonNull final MusicBrainzModels.Recording recording) {
        final Set<String> composers = new LinkedHashSet<>();
        final Set<String> lyricists = new LinkedHashSet<>();
        final Set<String> producers = new LinkedHashSet<>();
        if (recording.relations != null) {
            for (final MusicBrainzModels.Relation relation : recording.relations) {
                if ("producer".equals(relation.type) && (relation.artist != null)) {producers.add(relation.artist.name);}
                if ((relation.work == null) || (relation.work.relations == null)) {continue;}
                for (final MusicBrainzModels.Relation writer : relation.work.relations) {
                    if (writer.artist == null) {continue;}
                    if ("composer".equals(writer.type) || "writer".equals(writer.type)) {composers.add(writer.artist.name);}
                    if ("lyricist".equals(writer.type) || "writer".equals(writer.type)) {lyricists.add(writer.artist.name);}
                }
            }
        }
        final List<String> genres = new ArrayList<>();
        if (recording.genres != null) {
            final List<MusicBrainzModels.Genre> sorted = new ArrayList<>(recording.genres);
            sorted.sort((a, b) -> Integer.compare(b.count, a.count));
            for (final MusicBrainzModels.Genre genre : sorted) {
                if (genres.size() == MAX_GENRES) {break;}
                genres.add(genre.name);
            }
        }
        final String date = ((recording.firstReleaseDate == null) || recording.firstReleaseDate.isEmpty()) ? null : recording.firstReleaseDate;
        return new TrackInfo(date, new ArrayList<>(composers), new ArrayList<>(lyricists), new ArrayList<>(producers), genres,
                (recording.isrcs == null) ? new ArrayList<>() : new ArrayList<>(recording.isrcs),
                "https://musicbrainz.org/recording/" + recording.id);
    }
}
