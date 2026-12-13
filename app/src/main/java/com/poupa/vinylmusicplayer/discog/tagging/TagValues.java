package com.poupa.vinylmusicplayer.discog.tagging;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * The tags of an audio file as TagLib reads them, and the rules that turn them into the fields of a song and
 * back (PB-048, DEC-015: TagLib in place of jaudiotagger; PB-017: the rules of jaudiotagger's time stay).
 *
 * TagLib gives a property map, key to values, with the same upper-case keys for every format (TITLE, ARTIST,
 * ALBUMARTIST, GENRE, DISCNUMBER, TRACKNUMBER, DATE, LYRICS, REPLAYGAIN_TRACK_GAIN…): how each key is stored in
 * ID3v2, MP4, Vorbis comments or APE is TagLib's business. Values are kept as TagLib returns them, so that a
 * write sends back unchanged everything the editor did not touch.
 *
 * Pure: no Android and no TagLib call, so that the rules are tested on the JVM.
 */
public final class TagValues {
    @NonNull
    public static final TagValues EMPTY = new TagValues(Collections.emptyMap());

    /**
     * "ALBUM ARTIST", written by JRiver and some taggers in Vorbis comments: jaudiotagger read it when ALBUMARTIST
     * was missing and removed it when it wrote ALBUMARTIST; the same here
     */
    static final String JRIVER_ALBUM_ARTIST = "ALBUM ARTIST";
    /** Unsynchronized lyrics with a description (ID3v2 USLT) get the key "LYRICS:<description>" in TagLib */
    private static final String LYRICS_WITH_DESCRIPTION = FieldKey.LYRICS.property + ":";
    private static final int YEAR_LENGTH = 4; // yyyy

    /** Keys in upper case, values without nulls; sorted, so that a choice among keys does not depend on a hash */
    @NonNull
    private final TreeMap<String, String[]> properties = new TreeMap<>();

    public TagValues(@NonNull final Map<String, String[]> properties) {
        for (final Map.Entry<String, String[]> entry : properties.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) {continue;}
            final String key = entry.getKey().toUpperCase(Locale.ROOT);
            final List<String> values = new ArrayList<>();
            final String[] already = this.properties.get(key);
            if (already != null) {Collections.addAll(values, already);}
            for (final String value : entry.getValue()) {
                if (value != null) {values.add(value);}
            }
            this.properties.put(key, values.toArray(new String[0]));
        }
    }

    public boolean isEmpty() {
        return properties.isEmpty();
    }

    /** @return the values of the key as TagLib gave them, an empty list when the key is missing */
    @NonNull
    public List<String> all(@NonNull final String key) {
        final String[] values = properties.get(key.toUpperCase(Locale.ROOT));
        if (values == null) {return new ArrayList<>(0);}
        final List<String> result = new ArrayList<>(values.length);
        Collections.addAll(result, values);
        return result;
    }

    /** @return the first value of the key as TagLib gave it, null when the key is missing or has no value */
    @Nullable
    public String first(@NonNull final String key) {
        final String[] values = properties.get(key.toUpperCase(Locale.ROOT));
        return (values == null || values.length == 0) ? null : values[0];
    }

    /** @return the values of the field, with the fallback of album artist on "ALBUM ARTIST" */
    @NonNull
    public List<String> all(@NonNull final FieldKey key) {
        final List<String> values = all(key.property);
        if (values.isEmpty() && key == FieldKey.ALBUM_ARTIST) {return all(JRIVER_ALBUM_ARTIST);}
        return values;
    }

    /** @return the first value of the field as stored in the file, null when missing */
    @Nullable
    public String first(@NonNull final FieldKey key) {
        final List<String> values = all(key);
        return values.isEmpty() ? null : values.get(0);
    }

    // ---- Fields of a song, as the library reads them at import (TagExtractor)

    /** @return the first value trimmed, or the default value when it is missing or blank (title, album) */
    @Nullable
    public String text(@NonNull final FieldKey key, @Nullable final String defaultValue) {
        final String value = first(key);
        if (value == null) {return defaultValue;}
        final String trimmed = value.trim();
        return trimmed.isEmpty() ? defaultValue : trimmed;
    }

    /**
     * @return the names of a multi-value field (artists, album artists): the values of the file, and a single
     * value split at ";" as MultiValuesTagUtil does; an empty list when the file has none, as with jaudiotagger
     */
    @NonNull
    public List<String> names(@NonNull final FieldKey key) {
        return MultiValuesTagUtil.splitIfNeeded(all(key));
    }

    /** @return the genres: the first value of GENRE split at ";" (later values were ignored by jaudiotagger too) */
    @NonNull
    public List<String> genres() {
        return MultiValuesTagUtil.split(text(FieldKey.GENRE, ""));
    }

    /** @return the number of a track or disc field ("3/12" gives 3), or the default value */
    public int number(@NonNull final FieldKey key, final int defaultValue) {
        return parseNumber(text(key, null), defaultValue);
    }

    /** @return the year from the first four characters of DATE ("2001-05-03" gives 2001), or the default value */
    public int year(final int defaultValue) {
        return parseYear(text(FieldKey.YEAR, null), defaultValue);
    }

    /**
     * @return the unsynchronized lyrics: LYRICS, otherwise the first lyrics with a description (jaudiotagger took
     * the first USLT frame whatever its description); null when there are none
     */
    @Nullable
    public String lyrics() {
        final String plain = first(FieldKey.LYRICS);
        if (plain != null) {return plain;}
        for (final Map.Entry<String, String[]> entry : properties.entrySet()) {
            if (entry.getKey().startsWith(LYRICS_WITH_DESCRIPTION) && entry.getValue().length > 0) {
                return entry.getValue()[0];
            }
        }
        return null;
    }

    // ---- Tag editors

    /**
     * @return the text a tag editor shows for the field, null when the file has none: artists one per line, genres
     * of the first value one per line, the number of track and disc without the total ("3/12" shows 3), lyrics as
     * {@link #lyrics()}, the other fields their first value
     */
    @Nullable
    public String editorText(@NonNull final FieldKey key) {
        switch (key) {
            case ARTIST:
            case ALBUM_ARTIST:
                return MultiValuesTagUtil.tagEditorMerge(all(key));
            case GENRE:
                return MultiValuesTagUtil.tagEditorMerge(MultiValuesTagUtil.split(first(key)));
            case TRACK:
            case DISC_NO:
                return numberPart(first(key));
            case LYRICS:
                return lyrics();
            default:
                return first(key);
        }
    }

    /** @return a copy of the property map, to give back to TagLib */
    @NonNull
    public HashMap<String, String[]> toPropertyMap() {
        final HashMap<String, String[]> result = new HashMap<>(properties.size());
        for (final Map.Entry<String, String[]> entry : properties.entrySet()) {
            result.put(entry.getKey(), entry.getValue().clone());
        }
        return result;
    }

    /**
     * The property map to save after a tag editor, with the rules the editors had with jaudiotagger: a blank value
     * removes the field; artists and album artists become one value per line (or per ";" on a single line);
     * genres one value joined by ";"; the other fields the text trimmed. A track or disc number keeps the total of
     * the file ("3/12" edited to 4 becomes "4/12"), as jaudiotagger merged them.
     *
     * A field whose text is still the one the editor shows for this file ({@link #editorText}) is left as it is in
     * the file. The editors send every field, changed or not: jaudiotagger rewrote them all, which turned a
     * multi-value genre into its first value and added a copy of lyrics stored with a description; now only what
     * the user changed is rewritten. In the album editor the text shown is the first song's, so the other songs
     * still get it when theirs differs.
     *
     * TagLib replaces all the tags of the file with the map it receives and removes what is missing, so the map
     * starts from all the properties read from the file: what the editor does not show stays as it is.
     */
    @NonNull
    public HashMap<String, String[]> edited(@NonNull final Map<FieldKey, String> edits) {
        final HashMap<String, String[]> result = toPropertyMap();
        for (final Map.Entry<FieldKey, String> entry : edits.entrySet()) {
            final FieldKey key = entry.getKey();
            final String text = (entry.getValue() == null) ? "" : entry.getValue();
            final String trimmed = text.trim();
            final String shown = editorText(key);
            if (trimmed.equals((shown == null) ? "" : shown.trim())) {continue;} // unchanged
            if (key == FieldKey.ALBUM_ARTIST) {result.remove(JRIVER_ALBUM_ARTIST);}
            if (trimmed.isEmpty()) {
                result.remove(key.property);
                // jaudiotagger deleted every USLT frame, whatever its description
                if (key == FieldKey.LYRICS) {result.keySet().removeIf(k -> k.startsWith(LYRICS_WITH_DESCRIPTION));}
                continue;
            }
            switch (key) {
                case ARTIST:
                case ALBUM_ARTIST: {
                    final List<String> names = new ArrayList<>();
                    for (final String name : MultiValuesTagUtil.tagEditorSplit(text)) {
                        if (!name.trim().isEmpty()) {names.add(name.trim());}
                    }
                    if (names.isEmpty()) {result.remove(key.property);}
                    else {result.put(key.property, names.toArray(new String[0]));}
                    break;
                }
                case GENRE:
                    result.put(key.property, new String[]{MultiValuesTagUtil.merge(MultiValuesTagUtil.tagEditorSplit(text))});
                    break;
                case TRACK:
                case DISC_NO:
                    result.put(key.property, new String[]{mergeNumber(first(key), trimmed)});
                    break;
                default:
                    result.put(key.property, new String[]{trimmed});
                    break;
            }
        }
        return result;
    }

    // ---- Parsing rules

    /** @return the number before "/" of a track or disc value ("3/12" gives "3"), trimmed; null for null */
    @Nullable
    public static String numberPart(@Nullable final String value) {
        if (value == null) {return null;}
        final int slash = value.indexOf('/');
        return ((slash < 0) ? value : value.substring(0, slash)).trim();
    }

    /** @return the number of a track or disc value ("3/12" gives 3, " 03 " gives 3), or the default value */
    public static int parseNumber(@Nullable final String value, final int defaultValue) {
        final String number = numberPart(value);
        if (number == null || number.isEmpty()) {return defaultValue;}
        try {
            return Integer.parseInt(number);
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    /**
     * @return the value to write for a track or disc number: the edited text, with the total of the original value
     * when the edited text has none
     */
    @NonNull
    static String mergeNumber(@Nullable final String original, @NonNull final String edited) {
        if (original == null || edited.indexOf('/') >= 0) {return edited;}
        final int slash = original.indexOf('/');
        if (slash < 0) {return edited;}
        final String total = original.substring(slash + 1).trim();
        return total.isEmpty() ? edited : edited + "/" + total;
    }

    /** @return the year from the first four characters of a date, or the default value (shorter or not a number) */
    public static int parseYear(@Nullable final String date, final int defaultValue) {
        if (date == null || date.length() < YEAR_LENGTH) {return defaultValue;}
        try {
            return Integer.parseInt(date.substring(0, YEAR_LENGTH));
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }
}
