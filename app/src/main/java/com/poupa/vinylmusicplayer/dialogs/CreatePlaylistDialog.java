package com.poupa.vinylmusicplayer.dialogs;

import android.app.Activity;
import android.app.Dialog;
import android.os.Bundle;
import android.text.InputType;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.dialogs.base.Dialogs;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.util.PlaylistsUtil;
import com.poupa.vinylmusicplayer.util.SafeToast;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Karim Abou Zeid (kabouzeid), Aidan Follestad (afollestad)
 */
public class CreatePlaylistDialog extends DialogFragment {
    private static final String SONGS = "songs";

    @NonNull
    public static CreatePlaylistDialog create() {
        return create((Song) null);
    }

    @NonNull
    public static CreatePlaylistDialog create(@Nullable Song song) {
        ArrayList<Song> list = new ArrayList<>();
        if (song != null)
            list.add(song);
        return create(list);
    }

    @NonNull
    public static CreatePlaylistDialog create(List<? extends Song> songs) {
        CreatePlaylistDialog dialog = new CreatePlaylistDialog();
        Bundle args = new Bundle();
        args.putParcelableArrayList(SONGS, new ArrayList<>(songs));
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        final Activity activity = requireActivity();
        final Dialogs.TextInput input = Dialogs.textInput(activity, getString(R.string.playlist_name_empty), null,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        final AlertDialog dialog = Dialogs.builder(activity)
                .setTitle(R.string.new_playlist_title)
                .setView(input.layout)
                .setPositiveButton(R.string.create_action, (d, which) -> {
                    final String name = input.text().trim();
                    if (!name.isEmpty()) {
                        if (!PlaylistsUtil.doesPlaylistExist(name)) {
                            final long playlistId = PlaylistsUtil.createPlaylist(activity, name);
                            ArrayList<Song> songs = requireArguments().getParcelableArrayList(SONGS);
                            if (songs != null && !songs.isEmpty()) {
                                PlaylistsUtil.addToPlaylist(activity, songs, playlistId, true);
                            }
                        } else {
                            SafeToast.show(activity, activity.getResources().getString(R.string.playlist_exists, name));
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        return Dialogs.accent(dialog, d -> input.requireText(dialog));
    }
}
