// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.misc.queue;

import static org.junit.Assert.assertEquals;

import com.poupa.vinylmusicplayer.model.Song;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * The playing queue seen from the list on screen (PB-048): an entry is found in the queue of the service by its
 * unique id, and the undo of a removal stays within the queue as it is when the undo comes.
 */
public class QueueUndoAndIdentityTest {
    private static Song song(final long id, final String title) {
        return new Song(id, title, 0, 2012, 50, "", 0, 0, 0, "", new ArrayList<>());
    }

    private static StaticPlayingQueue queueOf(final String... titles) {
        final StaticPlayingQueue queue = new StaticPlayingQueue();
        final List<Song> songs = new ArrayList<>();
        for (int i = 0; i < titles.length; i++) {songs.add(song(100 + i, titles[i]));}
        queue.addAll(songs);
        queue.setCurrentPosition(0);
        return queue;
    }

    private static String titles(final List<? extends Song> songs) {
        final StringBuilder out = new StringBuilder();
        for (final Song s : songs) {out.append(s.title);}
        return out.toString();
    }

    /** Each entry of the queue points to its own place in the original order */
    private static void assertConsistent(final StaticPlayingQueue queue) {
        assertEquals(queue.getPlayingQueue().size(), queue.getOriginalPlayingQueue().size());
        for (final IndexedSong s : queue.getPlayingQueue()) {
            assertEquals(s.title, queue.getOriginalPlayingQueue().get(s.index).title);
        }
    }

    @Test
    public void anEntryIsFoundByItsUniqueIdNotByPositionNorBySong() {
        final StaticPlayingQueue queue = new StaticPlayingQueue();
        final Song a = song(1, "a");
        queue.addAll(List.of(a, song(2, "b"), a)); // the same song twice
        final IndexedSong secondA = queue.getPlayingQueue().get(2);

        assertEquals(2, IndexedSong.indexOfUniqueId(queue.getPlayingQueue(), secondA.getUniqueId()));
        queue.move(2, 0);
        assertEquals(0, IndexedSong.indexOfUniqueId(queue.getPlayingQueue(), secondA.getUniqueId()));
        queue.remove(0);
        assertEquals(-1, IndexedSong.indexOfUniqueId(queue.getPlayingQueue(), secondA.getUniqueId()));
        // Plain songs carry no unique id
        assertEquals(-1, IndexedSong.indexOfUniqueId(List.of(a), 0));
    }

    @Test
    public void undoAfterTheQueueWasShortenedGoesAtTheEnd() {
        final StaticPlayingQueue queue = queueOf("a", "b", "c", "d");
        final IndexedSong d = queue.getPlayingQueue().get(3);
        queue.remove(3); // swiped, undo offered at 3
        queue.remove(2); // then another song removed

        queue.addSongBackTo(3, d); // IndexOutOfBoundsException before

        assertEquals("abd", titles(queue.getPlayingQueue()));
        assertEquals(0, queue.getCurrentPosition());
        assertConsistent(queue);
    }

    @Test
    public void undoAfterTheQueueWasShortenedInShuffleMode() {
        final StaticPlayingQueue queue = queueOf("a", "b", "c", "d", "e");
        queue.setShuffle(StaticPlayingQueue.SHUFFLE_MODE_SHUFFLE);
        final IndexedSong last = queue.getPlayingQueue().get(4);
        queue.remove(4);
        queue.remove(0);
        queue.remove(0);

        queue.addSongBackTo(4, last);

        assertEquals(3, queue.size());
        assertEquals(last.title, queue.getPlayingQueue().get(2).title);
        assertConsistent(queue);
    }

    @Test
    public void undoAfterTheQueueWasClearedMakesTheSongCurrent() {
        final StaticPlayingQueue queue = queueOf("a", "b", "c");
        queue.setCurrentPosition(1);
        final IndexedSong b = queue.getPlayingQueue().get(1);
        queue.remove(1);
        queue.clear();

        queue.addSongBackTo(1, b);

        assertEquals("b", titles(queue.getPlayingQueue()));
        assertEquals(0, queue.getCurrentPosition());
        assertConsistent(queue);
    }

    @Test
    public void undoOfTheOnlySongKeepsAValidPosition() {
        final StaticPlayingQueue queue = queueOf("a");
        final IndexedSong a = queue.getPlayingQueue().get(0);
        queue.remove(0);

        queue.addSongBackTo(0, a);

        assertEquals("a", titles(queue.getPlayingQueue()));
        assertEquals(0, queue.getCurrentPosition()); // was 1, past the end
        assertConsistent(queue);
    }

    @Test
    public void undoInAnUnchangedQueueRestoresItAsBefore() {
        final StaticPlayingQueue queue = queueOf("a", "b", "c", "d");
        queue.setCurrentPosition(2);
        final IndexedSong b = queue.getPlayingQueue().get(1);
        queue.remove(1);

        queue.addSongBackTo(1, b);

        assertEquals("abcd", titles(queue.getPlayingQueue()));
        assertEquals(2, queue.getCurrentPosition());
        assertConsistent(queue);
    }
}
