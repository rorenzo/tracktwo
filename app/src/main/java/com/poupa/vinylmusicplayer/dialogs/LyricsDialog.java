package com.poupa.vinylmusicplayer.dialogs;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.afollestad.materialdialogs.MaterialDialog;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.model.lyrics.Lyrics;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
public class LyricsDialog extends DialogFragment {
    public static LyricsDialog create(@NonNull Lyrics lyrics) {
        LyricsDialog dialog = new LyricsDialog();
        Bundle args = new Bundle();
        args.putString("title", lyrics.song.getTitle());
        args.putString("lyrics", lyrics.getText());
        args.putString("source", lyrics.source);
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        //noinspection ConstantConditions
        // Lyrics found online name their source (PB-042)
        final String source = getArguments().getString("source");
        final String text = getArguments().getString("lyrics")
                + ((source == null) ? "" : "\n\n" + getString(R.string.lyrics_source, source));
        return new MaterialDialog.Builder(getActivity())
                .title(getArguments().getString("title"))
                .content(text)
                .build();
    }
}
