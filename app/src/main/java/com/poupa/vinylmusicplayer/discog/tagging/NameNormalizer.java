package com.poupa.vinylmusicplayer.discog.tagging;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rules of the name normalization at import, on a single text (PB-046, SPEC-LIB-01).
 *
 * Pure functions: no Android, no state. Each rule is conservative: it changes a name only in a form that cannot be
 * an intentional spelling (invisible characters, repeated spaces, the number of the track repeated in the title),
 * or unifies variants of the same word ("ft." and "featuring" become "feat.").
 */
public final class NameNormalizer {
    private NameNormalizer() {}

    // Control characters and the zero width space separate words: they become spaces
    private static final Pattern WORD_BREAK = Pattern.compile("[\\p{Cc}\\u200B]");
    // The other format characters (soft hyphen, BOM, direction marks, word joiner) sit inside words: removed.
    // Not the zero width non-joiner and joiner, which are part of the spelling in Indic, Persian and Arabic scripts
    // and in emoji sequences
    private static final Pattern FORMAT = Pattern.compile("[\\p{Cf}&&[^\\u200B\\u200C\\u200D]]");
    private static final Pattern SPACES = Pattern.compile("[\\s\\p{Zs}]+");
    /** "ft", "ft.", "feat", "feat.", "featuring" as a whole word after a space or an opening bracket */
    private static final Pattern FEAT = Pattern.compile("(?<=[\\s(\\[])(?:featuring|feat\\.?|ft\\.?)(?=\\s)", Pattern.CASE_INSENSITIVE);
    private static final String FEAT_MARK = " feat. ";
    /** Separators among the guests after "feat.": ", " and " & " (only there: "Simon & Garfunkel" stays whole) */
    private static final Pattern GUEST_SEPARATOR = Pattern.compile(",\\s+|\\s+&\\s+");
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");

    /** @return the text in composed Unicode form, without invisible characters, with single spaces, trimmed */
    @Nullable
    public static String clean(@Nullable final String text) {
        if (text == null) {return null;}
        final String composed = Normalizer.normalize(text, Normalizer.Form.NFC);
        // A zero width space becomes a space, not nothing: "A\u200BB" was meant as two words more often than one
        final String separated = WORD_BREAK.matcher(composed).replaceAll(" ");
        return SPACES.matcher(FORMAT.matcher(separated).replaceAll("")).replaceAll(" ").trim();
    }

    /** @return the text with "ft.", "ft", "feat" and "featuring" written "feat." */
    @NonNull
    public static String unifyFeaturing(@NonNull final String text) {
        return FEAT.matcher(text).replaceAll("feat.");
    }

    /**
     * @return the artists with the guests of "A feat. B, C & D" as artists of their own (A, B, C, D), without
     * repetitions (compared with {@link #key}), in order
     */
    @NonNull
    public static List<String> splitFeaturedArtists(@NonNull final List<String> artists) {
        final Map<String, String> result = new LinkedHashMap<>();
        for (final String artist : artists) {
            final int feat = artist.indexOf(FEAT_MARK);
            if (feat <= 0) {
                result.putIfAbsent(key(artist), artist);
                continue;
            }
            result.putIfAbsent(key(artist.substring(0, feat).trim()), artist.substring(0, feat).trim());
            for (final String guest : GUEST_SEPARATOR.split(artist.substring(feat + FEAT_MARK.length()))) {
                final String name = guest.trim();
                if (!name.isEmpty()) {result.putIfAbsent(key(name), name);}
            }
        }
        return new ArrayList<>(result.values());
    }

    /**
     * @return the title without the number of the track repeated in front ("03 - Title", "3. Title", "03_Title"),
     * when it is the number of this track and what remains contains a letter ("2.0" and "7 Seconds" stay)
     */
    @NonNull
    public static String stripTrackNumber(@NonNull final String title, final int trackNumber) {
        final int track = trackNumber % 1000; // MediaStore writes the disc in the thousands
        if (track <= 0) {return title;}
        final Matcher matcher = Pattern.compile("^0*" + track + "\\s*[-._]\\s*(.*\\p{L}.*)$").matcher(title);
        return matcher.matches() ? matcher.group(1).trim() : title;
    }

    /** @return the key under which two spellings count as the same name: no accents, lower case, plain apostrophes */
    @NonNull
    public static String key(@Nullable final String name) {
        final String cleaned = clean(name);
        if (cleaned == null) {return "";}
        final String decomposed = DIACRITICS.matcher(Normalizer.normalize(cleaned, Normalizer.Form.NFD)).replaceAll("");
        return decomposed.toLowerCase(Locale.ROOT).replace('’', '\'').replace('‘', '\'').replace('`', '\'').replace('´', '\'');
    }
}
