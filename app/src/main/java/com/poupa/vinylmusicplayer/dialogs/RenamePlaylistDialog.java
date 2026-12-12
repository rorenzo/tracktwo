package com.poupa.vinylmusicplayer.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.text.InputType;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.dialogs.base.Dialogs;
import com.poupa.vinylmusicplayer.util.PlaylistsUtil;

/**
 * @author Karim Abou Zeid (kabouzeid), Aidan Follestad (afollestad)
 */
public class RenamePlaylistDialog extends DialogFragment {

    private static final String PLAYLIST_ID = "playlist_id";

    @NonNull
    public static RenamePlaylistDialog create(long playlistId) {
        RenamePlaylistDialog dialog = new RenamePlaylistDialog();
        Bundle args = new Bundle();
        args.putLong(PLAYLIST_ID, playlistId);
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        long playlistId = requireArguments().getLong(PLAYLIST_ID);
        final Dialogs.TextInput input = Dialogs.textInput(requireActivity(), getString(R.string.playlist_name_empty),
                PlaylistsUtil.getNameForPlaylist(playlistId),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        final AlertDialog dialog = Dialogs.builder(requireActivity())
                .setTitle(R.string.rename_playlist_title)
                .setView(input.layout)
                .setPositiveButton(R.string.rename_action, (d, which) -> {
                    final String name = input.text().trim();
                    if (!name.isEmpty()) {
                        PlaylistsUtil.renamePlaylist(getActivity(), playlistId, name);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        return Dialogs.accent(dialog, d -> input.requireText(dialog));
    }
}
