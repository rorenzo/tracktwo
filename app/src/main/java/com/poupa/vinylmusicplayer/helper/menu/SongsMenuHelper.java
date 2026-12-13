package com.poupa.vinylmusicplayer.helper.menu;

// SPEC-VIT-01: remote sources use the common queue and remain separate from local-file operations.

import com.poupa.vinylmusicplayer.vitraccia.VitracciaSong;
import com.poupa.vinylmusicplayer.util.SafeToast;

import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.dialogs.AddToPlaylistDialog;
import com.poupa.vinylmusicplayer.dialogs.helper.DeleteSongsHelper;
import com.poupa.vinylmusicplayer.helper.MusicPlayerRemote;
import com.poupa.vinylmusicplayer.model.Song;

import java.util.Collection;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
public class SongsMenuHelper {
    public static void handleMenuClick(@NonNull final FragmentActivity activity, @NonNull final Collection<? extends Song> songs, final int menuItemId) {
        if (SongMenuHelper.localOnly(menuItemId) && songs.stream().anyMatch(VitracciaSong::isRemote)) {
            SafeToast.show(activity, R.string.vitraccia_local_only); return;
        }
        if (menuItemId == R.id.action_play_next) {
            MusicPlayerRemote.playNext(songs);
        } else if (menuItemId == R.id.action_add_to_current_playing) {
            MusicPlayerRemote.enqueue(songs);
        } else if (menuItemId == R.id.action_add_to_playlist) {
            AddToPlaylistDialog.create(songs).show(activity.getSupportFragmentManager(), "ADD_PLAYLIST");
        } else if (menuItemId == R.id.action_delete_from_device) {
            DeleteSongsHelper.delete(songs, activity.getSupportFragmentManager(), "DELETE_SONGS");
        }
    }
}
