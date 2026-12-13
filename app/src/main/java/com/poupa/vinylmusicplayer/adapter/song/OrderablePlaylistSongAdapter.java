package com.poupa.vinylmusicplayer.adapter.song;

import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.recyclerview.widget.RecyclerView;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.databinding.ItemGridBinding;
import com.poupa.vinylmusicplayer.databinding.ItemListBinding;
import com.poupa.vinylmusicplayer.dialogs.RemoveFromPlaylistDialog;
import com.poupa.vinylmusicplayer.helper.ReorderTouchHelper;
import com.poupa.vinylmusicplayer.interfaces.PaletteColorHolder;
import com.poupa.vinylmusicplayer.misc.queue.IndexedSong;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.ui.activities.base.AbsThemeActivity;
import com.poupa.vinylmusicplayer.util.ImageTheme.ThemeStyleUtil;
import com.poupa.vinylmusicplayer.util.ViewUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
public class OrderablePlaylistSongAdapter
        extends PlaylistSongAdapter
        implements ReorderTouchHelper.Host
{
    final long playlistId;
    final OnMoveItemListener onMoveItemListener;

    public OrderablePlaylistSongAdapter(
            @NonNull final AbsThemeActivity activity,
            final long playlistId, @NonNull final ArrayList<Song> dataSet,
            final boolean usePalette, @Nullable final PaletteColorHolder palette,
            @Nullable final OnMoveItemListener onMoveItemListener)
    {
        super(activity, dataSet, usePalette, palette);
        setMultiSelectMenuRes(R.menu.menu_playlists_songs_selection);
        this.playlistId = playlistId;
        this.onMoveItemListener = onMoveItemListener;
    }

    @Override
    public long getItemId(final int position) {
        // Shifting by -1, since the very first item is the OFFSET_ITEM
        final int adjustedPosition = position - 1;
        if (adjustedPosition < 0) {return OFFSET_ITEM_ID;}

        // Since the playlist may contain duplicates of same song,
        // the song's ID cannot be used as the recycle view item ID
        return ((IndexedSong)dataSet.get(adjustedPosition)).getUniqueId();
    }

    @NonNull
    @Override
    protected SongAdapter.ViewHolder createViewHolder(@NonNull ItemListBinding binding) {
        return new OrderablePlaylistSongAdapter.ViewHolder(binding);
    }

    @NonNull
    @Override
    protected SongAdapter.ViewHolder createViewHolder(@NonNull ItemGridBinding binding) {
        return new OrderablePlaylistSongAdapter.ViewHolder(binding);
    }

    @Override
    protected void onMultipleItemAction(@NonNull final MenuItem menuItem, @NonNull final Map<Integer, Song> selection) {
        if (menuItem.getItemId() == R.id.action_remove_from_playlist) {
            // Shifting by -1, since the very first item is the OFFSET_ITEM
            // Use LinkedHashMap to preserve the insertion order in the original selection
            final Map<Integer, Song> selectionWithShiftedPosition = new LinkedHashMap<>(selection.size());
            selection.keySet().iterator().forEachRemaining(
                    position -> selectionWithShiftedPosition.put(position - 1, selection.get(position))
            );

            RemoveFromPlaylistDialog
                    .create(playlistId, selectionWithShiftedPosition)
                    .show(activity.getSupportFragmentManager(), RemoveFromPlaylistDialog.TAG);
            return;
        }
        super.onMultipleItemAction(menuItem, selection);
    }

    /** Set by the playlist screen when it attaches the touch helper: drag handle and cover start a drag */
    @Nullable
    private ReorderTouchHelper touchHelper;

    public void setTouchHelper(@Nullable final ReorderTouchHelper touchHelper) {
        this.touchHelper = touchHelper;
    }

    @Override
    public void swapDataSet(final List<? extends Song> dataSet) {
        // The playlist read again (e.g. after a change of the media store) during a drag: the positions saved by the
        // drag belong to the old list and would move another song of the playlist
        if (touchHelper != null) {touchHelper.onDataSetReplaced();}
        super.swapDataSet(dataSet);
    }

    // ---- ReorderTouchHelper.Host (PB-048); position 0 is the header (OFFSET_ITEM)

    @Override
    public boolean canDrag(@NonNull final RecyclerView.ViewHolder holder) {
        return (holder instanceof ViewHolder) && (onMoveItemListener != null) && (holder.getBindingAdapterPosition() > 0);
    }

    @Override
    public boolean canDropAt(final int position) {
        return position > 0;
    }

    @Override
    public boolean canSwipe(@NonNull final RecyclerView.ViewHolder holder, final float x, final float y) {
        return false;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onDragMove(final int from, final int to) {
        final List<Song> songs = (List<Song>) dataSet;
        songs.add(to - 1, songs.remove(from - 1));
        notifyItemMoved(from, to);
    }

    @Override
    public void onDragDone(final int from, final int to) {
        if (onMoveItemListener != null) {
            onMoveItemListener.onMoveItem(from - 1, to - 1);
        }
    }

    @Override
    public void onSwiped(@NonNull final RecyclerView.ViewHolder holder, final int position) {}

    /** Called once when a dragged song is dropped, with positions in the playlist (the list on screen is already moved) */
    public interface OnMoveItemListener {
        void onMoveItem(int fromPosition, int toPosition);
    }

    public class ViewHolder extends PlaylistSongAdapter.ViewHolder {
        public ViewHolder(@NonNull ItemListBinding binding) {
            super(binding);
            if (onMoveItemListener != null) {
                dragView.setVisibility(View.VISIBLE);

                ThemeStyleUtil.getInstance().setDragView((AppCompatImageView)dragView);
                if (touchHelper != null) {
                    touchHelper.setDragHandle(this, dragView);
                    if (image != null) {touchHelper.setDragHandle(this, image);}
                }
            } else {
                dragView.setVisibility(View.GONE);
            }
        }

        public ViewHolder(@NonNull ItemGridBinding binding) {
            super(binding);
        }

        @Override
        protected int getSongMenuRes() {
            return R.menu.menu_item_playlist_song;
        }

        @Override
        protected boolean onSongMenuItemClick(MenuItem item) {
            if (item.getItemId() == R.id.action_remove_from_playlist) {
                RemoveFromPlaylistDialog
                        // Shifting by -1, since the very first item is the OFFSET_ITEM
                        .create(playlistId, getBindingAdapterPosition() - 1, getSong())
                        .show(activity.getSupportFragmentManager(), RemoveFromPlaylistDialog.TAG);
                return true;
            }
            return super.onSongMenuItemClick(item);
        }

    }
}
