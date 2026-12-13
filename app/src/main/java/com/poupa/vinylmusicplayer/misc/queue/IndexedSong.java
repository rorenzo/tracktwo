package com.poupa.vinylmusicplayer.misc.queue;

import androidx.annotation.NonNull;

import com.poupa.vinylmusicplayer.model.Song;

import java.util.List;

public class IndexedSong extends Song {

    public static final int INVALID_INDEX = -1;
    public static final IndexedSong EMPTY_INDEXED_SONG = new IndexedSong(Song.EMPTY_SONG, INVALID_INDEX, INVALID_INDEX);

    public int index;
    private long uniqueId;

    public IndexedSong(Song song, int index, long uniqueId) {
        super(song);

        if (index < 0 && !song.equals(Song.EMPTY_SONG)) {
            throw new IllegalArgumentException("Bad index=" + index);
        }
        this.index = index;

        this.uniqueId = uniqueId;
    }

    public boolean isQuickEqual(@NonNull final Song song) {
        boolean ret = super.isQuickEqual(song);

        if (ret && (getClass() == song.getClass())) {
            final IndexedSong indexedSong = (IndexedSong) song;
            ret = ((indexedSong.index == INVALID_INDEX) || (index == indexedSong.index));
        }

        return ret;
    }

    @Override
    public String toString() {
        return "{"+ index + ", " + title + "}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;

        return (index == ((IndexedSong)o).index);
    }

    public void setUniqueId(long uniqueId) {
        this.uniqueId = uniqueId;
    }

    public long getUniqueId() {
        return uniqueId;
    }

    /**
     * @return where the entry with this unique id is in a queue, -1 if the queue no longer has it. The list on
     * screen may lag behind the queue of the service (its update comes by broadcast): an entry chosen on screen is
     * found in the service by identity, not by position (PB-048)
     */
    public static int indexOfUniqueId(@NonNull final List<? extends Song> queue, final long uniqueId) {
        for (int i = 0; i < queue.size(); i++) {
            final Song song = queue.get(i);
            if ((song instanceof IndexedSong) && (((IndexedSong) song).uniqueId == uniqueId)) {return i;}
        }
        return -1;
    }

    @Override
    public int hashCode() {
        return 31 * super.hashCode() + index;
    }
}
