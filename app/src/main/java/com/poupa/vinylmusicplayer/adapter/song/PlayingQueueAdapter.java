package com.poupa.vinylmusicplayer.adapter.song;

import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.poupa.vinylmusicplayer.theme.ATHUtil;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.databinding.ItemGridBinding;
import com.poupa.vinylmusicplayer.databinding.ItemListBinding;
import com.poupa.vinylmusicplayer.helper.MusicPlayerRemote;
import com.poupa.vinylmusicplayer.helper.ReorderTouchHelper;
import com.poupa.vinylmusicplayer.interfaces.PaletteColorHolder;
import com.poupa.vinylmusicplayer.misc.queue.IndexedSong;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.ui.activities.base.AbsThemeActivity;
import com.poupa.vinylmusicplayer.util.PlayingSongDecorationUtil;
import com.poupa.vinylmusicplayer.util.ViewUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
public class PlayingQueueAdapter extends SongAdapter implements ReorderTouchHelper.Host {

    private static final int HISTORY = 0;
    private static final int CURRENT = 1;
    private static final int UP_NEXT = 2;

    public IndexedSong songToRemove;

    static Snackbar currentlyShownSnackbar;

    private int current;

    /** Set by the player when it attaches the touch helper: the track number of each item is its drag handle */
    @Nullable
    private ReorderTouchHelper touchHelper;
    /** Locks the sliding panel while an item is swiped */
    @Nullable
    private java.util.function.Consumer<Boolean> onSwipeStateChanged;

    public PlayingQueueAdapter(@NonNull final AbsThemeActivity activity, List<? extends Song> dataSet, int current, boolean usePalette, @Nullable PaletteColorHolder palette) {
        // A copy: the queue of the service is its own list, and a drag moves items on screen before the drop
        super(activity, new ArrayList<>(dataSet), R.layout.item_list, usePalette, palette);
        this.showAlbumImage = false; // We don't want to load it in this adapter
        this.current = current;
    }

    @NonNull
    @Override
    protected SongAdapter.ViewHolder createViewHolder(@NonNull ItemListBinding binding) {
        return new ViewHolder(binding);
    }

    @NonNull
    @Override
    protected SongAdapter.ViewHolder createViewHolder(@NonNull ItemGridBinding binding) {
        return new ViewHolder(binding);
    }

    @Override
    public long getItemId(int position) {
        // From the list on screen, not from the queue of the service: during a drag the two differ, and a row bound
        // meanwhile would take the id of another one, even of the dragged item (PB-048)
        final Song song = dataSet.get(position);
        return (song instanceof IndexedSong) ? ((IndexedSong) song).getUniqueId() : super.getItemId(position); // the unique id, not song.id: a song can be twice in the queue
    }

    @Override
    public void onBindViewHolder(@NonNull SongAdapter.ViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);

        PlayingSongDecorationUtil.decorate(this, holder, dataSet.get(position), activity); // the song on screen, see getItemId

        if (holder.imageText != null) {
            holder.imageText.setText(String.valueOf(position - current));
        }

        if (holder.getItemViewType() == HISTORY) {
            setAlpha(holder);
        }
    }

    @Override
    public int getItemViewType(int position) {
        if (position < current) {
            return HISTORY;
        } else if (position > current) {
            return UP_NEXT;
        }
        return CURRENT;
    }

    public void swapDataSet(List<? extends Song> dataSet, int position) {
        if (touchHelper != null) {touchHelper.onDataSetReplaced();} // a drag in progress must not commit positions of the old list
        this.dataSet = new ArrayList<>(dataSet); // see the constructor
        current = position;
        notifyDataSetChanged();
    }

    public void setCurrent(int current) {
        this.current = current;
        notifyDataSetChanged();
    }

    protected void setAlpha(SongAdapter.ViewHolder holder) {
        final float alpha = 0.5f;
        if (holder.image != null) {
            holder.image.setAlpha(alpha);
        }
        if (holder.title != null) {
            holder.title.setAlpha(alpha);
        }
        if (holder.text != null) {
            holder.text.setAlpha(alpha);
        }
        if (holder.imageText != null) {
            holder.imageText.setAlpha(alpha);
        }
        if (holder.paletteColorContainer != null) {
            holder.paletteColorContainer.setAlpha(alpha);
        }
    }

    public void setTouchHelper(@Nullable final ReorderTouchHelper touchHelper,
                               @Nullable final java.util.function.Consumer<Boolean> onSwipeStateChanged) {
        this.touchHelper = touchHelper;
        this.onSwipeStateChanged = onSwipeStateChanged;
    }

    // ---- ReorderTouchHelper.Host (PB-048)

    @Override
    public boolean canDrag(@NonNull final RecyclerView.ViewHolder holder) {
        return holder instanceof ViewHolder;
    }

    @Override
    public boolean canDropAt(final int position) {
        return true;
    }

    @Override
    public boolean canSwipe(@NonNull final RecyclerView.ViewHolder viewHolder, final float x, final float y) {
        if (!(viewHolder instanceof ViewHolder)) {return false;}
        final ViewHolder holder = (ViewHolder) viewHolder;
        // Not from the drag handle (the track number on the left)
        if ((holder.imageText != null) && ViewUtil.hitTest(holder.imageText, (int) x, (int) y)) {return false;}
        // Not from a title long enough to scroll sideways: the finger scrolls it
        final Rect scrollViewRect = holder.titleScrollview.getScrollViewRect();
        final float margin = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 16,
                holder.titleScrollview.getContext().getResources().getDisplayMetrics());
        final boolean touchedScrollView = (x > scrollViewRect.left) && (x < scrollViewRect.right)
                && (y < (scrollViewRect.bottom - scrollViewRect.top + margin));
        return !(holder.titleScrollview.isScrollable() && touchedScrollView);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onDragMove(final int from, final int to) {
        final List<Song> songs = (List<Song>) dataSet;
        songs.add(to, songs.remove(from));
        notifyItemMoved(from, to);
    }

    @Override
    public void onDragDone(final int from, final int to) {
        // The song dropped is the one now at `to` on screen; the queue of the service may have changed with its update
        // not here yet, so the song is found there by identity: `from` could now be another song
        final int queueFrom = (to < dataSet.size()) ? indexInQueue(dataSet.get(to)) : -1;
        // The service sends the new queue, which replaces the list on screen
        if (queueFrom >= 0) {MusicPlayerRemote.moveSong(queueFrom, to);}
    }

    /** @return where a song of the list on screen is in the queue of the service, -1 if no longer there */
    private static int indexInQueue(@NonNull final Song song) {
        return (song instanceof IndexedSong)
                ? IndexedSong.indexOfUniqueId(MusicPlayerRemote.getPlayingQueue(), ((IndexedSong) song).getUniqueId())
                : -1;
    }

    @Override
    public void onSwipeStateChanged(final boolean swiping) {
        if (onSwipeStateChanged != null) {onSwipeStateChanged.accept(swiping);}
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onSwiped(@NonNull final RecyclerView.ViewHolder holder, final int position) {
        // The song swiped is the one on screen: found in the queue of the service by identity, since the queue may have
        // changed with its update not here yet (by position, another song would be removed)
        final int queuePosition = indexInQueue(dataSet.get(position));
        if (queuePosition >= 0) {
            final IndexedSong songToRemove = MusicPlayerRemote.getIndexedSongAt(queuePosition);
            final boolean isPlayingSongToRemove = MusicPlayerRemote.isPlaying(songToRemove);
            initializeSnackBar(this, dataSet.get(position).getTitle(), queuePosition, activity, isPlayingSongToRemove);
            setSongToRemove(songToRemove);
        }
        // Off the list on screen at once, then the service sends the queue without it
        ((List<Song>) dataSet).remove(position);
        notifyItemRemoved(position);
        if (queuePosition >= 0) {MusicPlayerRemote.removeFromQueue(queuePosition);}
    }

    public class ViewHolder extends SongAdapter.ViewHolder {
        public ViewHolder(@NonNull ItemListBinding binding) {
            super(binding);
            // The track number on the left is the drag handle (PB-048)
            if ((touchHelper != null) && (imageText != null)) {touchHelper.setDragHandle(this, imageText);}
        }

        public ViewHolder(@NonNull ItemGridBinding binding) {
            super(binding);
        }

        @Override
        protected int getSongMenuRes() {
            return R.menu.menu_item_playing_queue_song;
        }

        @Override
        protected boolean onSongMenuItemClick(MenuItem item) {
            if (item.getItemId() == R.id.action_remove_from_playing_queue) {
                final int position = getAdapterPosition();
                MusicPlayerRemote.removeFromQueue(position);

                return true;
            }
            return super.onSongMenuItemClick(item);
        }

    }

    private static Integer getBackgroundColor(AppCompatActivity activity){
        View view = activity.findViewById(R.id.color_background); // cardPlayerFragment
        if (view == null) {
            view = activity.findViewById(R.id.player_status_bar); // flatPlayerFragment
        }

        Drawable background = view.getBackground();
        if (background instanceof ColorDrawable) {
            return ((ColorDrawable) background).getColor();
        } else {
            return null;
        }
    }

    /** @param position where the song was in the queue of the service, for the undo */
    static void initializeSnackBar(final PlayingQueueAdapter adapter, final String title, final int position,
                                          final AppCompatActivity activity,
                                          final boolean isPlayingSongToRemove) {

        CharSequence snackBarTitle = activity.getString(R.string.snack_bar_title_removed_song);

        Snackbar snackbar = Snackbar.make(activity.findViewById(R.id.content_container),
                snackBarTitle,
                Snackbar.LENGTH_LONG);

        TextView songTitle = snackbar.getView().findViewById(R.id.snackbar_text);

        songTitle.setSingleLine();
        songTitle.setEllipsize(TextUtils.TruncateAt.END);
        songTitle.setText(title + " " + snackBarTitle);

        Integer color = getBackgroundColor(activity);
        if (color == null) {
            if (ATHUtil.isWindowBackgroundDark(activity)) {
                color = Color.BLACK;
            } else {
                color = Color.WHITE;
            }
        }
        snackbar.setAction(R.string.snack_bar_action_undo, v -> {
            // The queue may have been shortened, replaced or cleared while the snackbar stayed: the song goes back
            // where it was, or at the end of a shorter queue (as StaticPlayingQueue.addSongBackTo, which also checks)
            final int at = Math.min(position, MusicPlayerRemote.getPlayingQueue().size());
            MusicPlayerRemote.addSongBackTo(at, adapter.getSongToRemove());
            //If playing and currently playing song is removed, then added back, then play it at
            //current song progress
            if (isPlayingSongToRemove) {
                MusicPlayerRemote.playSongAt(at, false);
            }
        })
        .setActionTextColor(color)
        .show();


        //Fixes Snackbar not showing when it replaces another Snackbar
        //See: https://stackoverflow.com/questions/43680655/snackbar-sometimes-doesnt-show-up-when-it-replaces-another-one
        currentlyShownSnackbar = snackbar;

    }

    void setSongToRemove (@NonNull IndexedSong song){
        songToRemove = song;
    }

    private IndexedSong getSongToRemove(){
        return songToRemove;
    }
}
