package com.poupa.vinylmusicplayer.discog.tagging;

import androidx.annotation.NonNull;

/**
 * Fields written by the tag editors, each with the TagLib property that holds it (PB-048).
 *
 * The constants have the names of jaudiotagger's FieldKey, which the editors used before TagLib, so that the
 * editors keep their code. TagLib maps each property to the field of the format: TITLE is TIT2 in ID3v2,
 * ©nam in MP4 and TITLE in Vorbis comments; DATE is TDRC (ID3v2.4) or ©day; TRACKNUMBER is TRCK or trkn;
 * LYRICS is USLT or ©lyr.
 */
public enum FieldKey {
    TITLE("TITLE"),
    ALBUM("ALBUM"),
    ARTIST("ARTIST"),
    ALBUM_ARTIST("ALBUMARTIST"),
    GENRE("GENRE"),
    YEAR("DATE"),
    TRACK("TRACKNUMBER"),
    DISC_NO("DISCNUMBER"),
    LYRICS("LYRICS");

    /** Key of the property in TagLib's property map */
    @NonNull
    public final String property;

    FieldKey(@NonNull final String property) {
        this.property = property;
    }
}
