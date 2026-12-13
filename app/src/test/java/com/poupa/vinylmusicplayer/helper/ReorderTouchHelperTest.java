// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.helper;

import static org.junit.Assert.assertEquals;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Bookkeeping of a drag in ReorderTouchHelper (PB-048): the whole move is committed once, at the drop, and the
 * positions of a list replaced during the drag are never committed. The touch itself needs a device.
 */
public class ReorderTouchHelperTest {
    private static final class RecordingHost implements ReorderTouchHelper.Host {
        final List<String> moves = new ArrayList<>();
        final List<String> done = new ArrayList<>();

        @Override
        public boolean canDrag(@NonNull final RecyclerView.ViewHolder holder) {return true;}

        @Override
        public boolean canDropAt(final int position) {return true;}

        @Override
        public boolean canSwipe(@NonNull final RecyclerView.ViewHolder holder, final float downX, final float downY) {return false;}

        @Override
        public void onDragMove(final int from, final int to) {moves.add(from + ">" + to);}

        @Override
        public void onDragDone(final int from, final int to) {done.add(from + ">" + to);}

        @Override
        public void onSwiped(@NonNull final RecyclerView.ViewHolder holder, final int position) {}
    }

    private final RecordingHost host = new RecordingHost();
    private final ReorderTouchHelper helper = new ReorderTouchHelper(host);

    /** What ItemTouchHelper calls when the finger goes up, or the gesture is cancelled: it does not tell them apart */
    private void drop() {
        helper.onSelectedChanged(null, ItemTouchHelper.ACTION_STATE_IDLE);
    }

    @Test
    public void theWholeMoveIsCommittedOnceAtTheDrop() {
        helper.moved(2, 3);
        helper.moved(3, 4);
        helper.moved(4, 5);
        assertEquals(List.of("2>3", "3>4", "4>5"), host.moves);
        assertEquals(List.of(), host.done);

        drop();
        assertEquals(List.of("2>5"), host.done);

        drop(); // nothing left to commit
        assertEquals(List.of("2>5"), host.done);
    }

    @Test
    public void anItemBroughtBackWhereItWasCommitsNothing() {
        helper.moved(2, 3);
        helper.moved(3, 2);
        drop();
        assertEquals(List.of(), host.done);
    }

    @Test
    public void twoDragsInARowAreCommittedApart() {
        // The second drag may start while the first item is still settling: each one is committed at its own drop
        helper.moved(1, 2);
        drop();
        helper.moved(6, 5);
        drop();
        assertEquals(List.of("1>2", "6>5"), host.done);
    }

    @Test
    public void aListReplacedDuringTheDragRestartsItFromTheNewPosition() {
        helper.moved(2, 3);
        helper.moved(3, 4);
        helper.onDataSetReplaced(); // e.g. the service sent its queue: the item is now at 6 in the new list
        helper.moved(6, 7);
        drop();
        assertEquals(List.of("6>7"), host.done);
    }

    @Test
    public void aListReplacedWithNoMoveAfterCommitsNothing() {
        // The positions saved before belong to the old list: committing them would move another item
        helper.moved(2, 3);
        helper.onDataSetReplaced();
        drop();
        assertEquals(List.of(), host.done);
    }
}
