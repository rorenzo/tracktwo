package com.poupa.vinylmusicplayer.misc;

import android.view.View;
import android.widget.AbsListView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/**
 * How far a list has scrolled from its top, for the parallax headers of the album and artist pages (PB-048: in place
 * of the abandoned android-observablescrollview).
 *
 * The lists have a top padding as tall as the header and do not clip it: at rest the first item sits at the padding,
 * and the offset is how much it went above it. Exact while the first item is on screen, which is all the header
 * needs; once it is gone the offset is just "past the header".
 */
public final class ScrollOffsets {
    private ScrollOffsets() {}

    /** Offset reported once the first item has left the screen: beyond any header */
    public static final int PAST_FIRST_ITEM = Integer.MAX_VALUE / 4;

    public interface Listener {
        /** @param offset pixels scrolled from the top (0 at rest), {@link #PAST_FIRST_ITEM} once the first item is gone */
        void onScrollChanged(int offset);
    }

    static int offset(final int firstVisiblePosition, final View firstChild, final int paddingTop) {
        if ((firstVisiblePosition != 0) || (firstChild == null)) {return (firstChild == null) ? 0 : PAST_FIRST_ITEM;}
        return paddingTop - firstChild.getTop();
    }

    public static int of(@NonNull final RecyclerView list) {
        final View first = list.getChildAt(0);
        final int position = (first == null) ? RecyclerView.NO_POSITION : list.getChildAdapterPosition(first);
        return offset((position == RecyclerView.NO_POSITION) ? 0 : position, first, list.getPaddingTop());
    }

    public static int of(@NonNull final AbsListView list) {
        return offset(list.getFirstVisiblePosition(), list.getChildAt(0), list.getPaddingTop());
    }

    public static void observe(@NonNull final RecyclerView list, @NonNull final Listener listener) {
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull final RecyclerView recyclerView, final int dx, final int dy) {
                listener.onScrollChanged(of(recyclerView));
            }
        });
    }

    public static void observe(@NonNull final AbsListView list, @NonNull final Listener listener) {
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(final AbsListView view, final int scrollState) {}

            @Override
            public void onScroll(final AbsListView view, final int firstVisibleItem, final int visibleItemCount, final int totalItemCount) {
                listener.onScrollChanged(of(view));
            }
        });
    }
}
