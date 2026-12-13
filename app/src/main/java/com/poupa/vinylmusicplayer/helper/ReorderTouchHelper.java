package com.poupa.vinylmusicplayer.helper;

import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Drag to reorder and swipe to remove in a list (playing queue, playlists), with ItemTouchHelper of AndroidX in
 * place of the abandoned advrecyclerview (PB-048).
 *
 * As before: a drag starts only from a handle of the item (no long press, which opens the selection); while
 * dragging, the item moves only in the list on screen, and the move is committed once, when the item is dropped;
 * a swipe can be refused depending on where the finger went down (the scrolling title of the queue).
 *
 * The list on screen may be replaced during a drag (the service sends its queue, the playlist is read again): the
 * adapter then calls {@link #onDataSetReplaced()}, and the drag goes on from where its item is in the new list.
 */
public final class ReorderTouchHelper extends ItemTouchHelper.Callback {
    /** What the list allows and does */
    public interface Host {
        boolean canDrag(@NonNull RecyclerView.ViewHolder holder);

        /** @return whether the dragged item may go to this adapter position (e.g. not over a header) */
        boolean canDropAt(int position);

        /** @param downX where the finger went down, in the coordinates of the item view; downY the same */
        boolean canSwipe(@NonNull RecyclerView.ViewHolder holder, float downX, float downY);

        /** Moves the item in the list on screen only, and notifies the move */
        void onDragMove(int from, int to);

        /** The item was dropped: commit the whole move */
        void onDragDone(int from, int to);

        void onSwiped(@NonNull RecyclerView.ViewHolder holder, int position);

        /** A swipe starts or ends: the containers that also react to the finger should stay still meanwhile */
        default void onSwipeStateChanged(boolean swiping) {}
    }

    private final Host host;
    private final ItemTouchHelper touchHelper;
    private int dragFrom = RecyclerView.NO_POSITION;
    private int dragTo = RecyclerView.NO_POSITION;
    private float downX;
    private float downY;
    private boolean swiping;

    public ReorderTouchHelper(@NonNull final Host host) {
        this.host = host;
        touchHelper = new ItemTouchHelper(this);
    }

    /** Attaches to the list; the position of the finger is recorded first, for {@link Host#canSwipe} */
    public void attachToRecyclerView(@NonNull final RecyclerView recyclerView) {
        recyclerView.addOnItemTouchListener(new RecyclerView.SimpleOnItemTouchListener() {
            @Override
            public boolean onInterceptTouchEvent(@NonNull final RecyclerView rv, @NonNull final MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    final View child = rv.findChildViewUnder(e.getX(), e.getY());
                    downX = (child == null) ? e.getX() : e.getX() - child.getLeft();
                    downY = (child == null) ? e.getY() : e.getY() - child.getTop();
                }
                return false;
            }
        });
        touchHelper.attachToRecyclerView(recyclerView);
    }

    public void detach() {
        touchHelper.attachToRecyclerView(null);
    }

    /** Makes a view of the item its drag handle: touching it starts the drag */
    @SuppressLint("ClickableViewAccessibility")
    public void setDragHandle(@NonNull final RecyclerView.ViewHolder holder, @NonNull final View handle) {
        handle.setOnTouchListener((v, event) -> {
            if ((event.getActionMasked() == MotionEvent.ACTION_DOWN) && host.canDrag(holder)) {
                touchHelper.startDrag(holder);
            }
            return false;
        });
    }

    @Override
    public boolean isLongPressDragEnabled() {
        return false;
    }

    @Override
    public int getMovementFlags(@NonNull final RecyclerView recyclerView, @NonNull final RecyclerView.ViewHolder holder) {
        final int drag = host.canDrag(holder) ? (ItemTouchHelper.UP | ItemTouchHelper.DOWN) : 0;
        final int swipe = host.canSwipe(holder, downX, downY) ? (ItemTouchHelper.START | ItemTouchHelper.END) : 0;
        return makeMovementFlags(drag, swipe);
    }

    @Override
    public boolean onMove(@NonNull final RecyclerView recyclerView, @NonNull final RecyclerView.ViewHolder holder,
                          @NonNull final RecyclerView.ViewHolder target) {
        final int from = holder.getBindingAdapterPosition();
        final int to = target.getBindingAdapterPosition();
        if ((from == RecyclerView.NO_POSITION) || (to == RecyclerView.NO_POSITION) || !host.canDropAt(to)) {return false;}
        moved(from, to);
        return true;
    }

    /** One step of a drag, between two positions of the list on screen (package-private for the tests) */
    void moved(final int from, final int to) {
        if (dragFrom == RecyclerView.NO_POSITION) {dragFrom = from;}
        dragTo = to;
        host.onDragMove(from, to);
    }

    /**
     * The adapter replaced its list (e.g. with the queue sent by the service): the positions saved by a drag in
     * progress belong to the old list, and committing them would move another item. The drag goes on from where
     * its item is in the new list (the next {@link #onMove} sets the start again); what it moved before is not
     * committed, since the new list does not have it.
     */
    public void onDataSetReplaced() {
        dragFrom = RecyclerView.NO_POSITION;
        dragTo = RecyclerView.NO_POSITION;
    }

    @Override
    public void onSwiped(@NonNull final RecyclerView.ViewHolder holder, final int direction) {
        final int position = holder.getBindingAdapterPosition();
        if (position != RecyclerView.NO_POSITION) {host.onSwiped(holder, position);}
    }

    @Override
    public void onSelectedChanged(final RecyclerView.ViewHolder holder, final int actionState) {
        super.onSelectedChanged(holder, actionState);
        // A drag ends here, at the drop, with the finger up or cancelled: ItemTouchHelper handles both alike, and the
        // item is already where onMove put it on screen. Not in clearView, which comes only after the animation that
        // settles the item: meanwhile a new drag could start, or a new list arrive, and mix with this one
        commitDrag();
        final boolean nowSwiping = actionState == ItemTouchHelper.ACTION_STATE_SWIPE;
        if (nowSwiping != swiping) {
            swiping = nowSwiping;
            host.onSwipeStateChanged(swiping);
        }
    }

    @Override
    public void clearView(@NonNull final RecyclerView recyclerView, @NonNull final RecyclerView.ViewHolder holder) {
        super.clearView(recyclerView, holder);
        if (swiping) {
            swiping = false;
            host.onSwipeStateChanged(false);
        }
    }

    private void commitDrag() {
        if ((dragFrom != RecyclerView.NO_POSITION) && (dragFrom != dragTo)) {
            host.onDragDone(dragFrom, dragTo);
        }
        dragFrom = RecyclerView.NO_POSITION;
        dragTo = RecyclerView.NO_POSITION;
    }
}
