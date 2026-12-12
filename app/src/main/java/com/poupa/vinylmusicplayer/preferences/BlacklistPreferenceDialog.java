package com.poupa.vinylmusicplayer.preferences;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Html;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.dialogs.BlacklistFolderChooserDialog;
import com.poupa.vinylmusicplayer.dialogs.base.Dialogs;
import com.poupa.vinylmusicplayer.provider.BlacklistStore;

import java.io.File;
import java.util.ArrayList;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
public class BlacklistPreferenceDialog extends DialogFragment implements BlacklistFolderChooserDialog.FolderCallback {
    private ArrayAdapter<String> pathsAdapter;

    private ArrayList<String> paths;

    public static BlacklistPreferenceDialog newInstance() {
        return new BlacklistPreferenceDialog();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        BlacklistFolderChooserDialog blacklistFolderChooserDialog = (BlacklistFolderChooserDialog) getChildFragmentManager().findFragmentByTag("FOLDER_CHOOSER");
        if (blacklistFolderChooserDialog != null) {
            blacklistFolderChooserDialog.setCallback(this);
        }

        refreshBlacklistData();
        final Context context = requireContext();
        pathsAdapter = new ArrayAdapter<>(context, android.R.layout.simple_list_item_1, new ArrayList<>(paths));
        final ListView list = new ListView(context);
        list.setAdapter(pathsAdapter);
        list.setOnItemClickListener((parent, view, i, id) -> {
            final String path = pathsAdapter.getItem(i);
            Dialogs.accent(Dialogs.builder(context)
                    .setTitle(R.string.remove_from_blacklist)
                    .setMessage(Html.fromHtml(getString(R.string.do_you_want_to_remove_from_the_blacklist, path)))
                    .setPositiveButton(R.string.remove_action, (d, which) -> {
                        BlacklistStore.getInstance(context).removePath(new File(path));
                        refreshBlacklistData();
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .create()).show();
        });
        // "Clear" and "Add" open another dialog and keep this one open (PB-048: AlertDialog in place of material-dialogs)
        final AlertDialog dialog = Dialogs.builder(context)
                .setTitle(R.string.blacklist)
                .setView(list)
                .setPositiveButton(android.R.string.ok, null)
                .setNeutralButton(R.string.clear_action, null)
                .setNegativeButton(R.string.add_action, null)
                .create();
        return Dialogs.accent(dialog, shown -> {
            Dialogs.keepOpen(dialog, DialogInterface.BUTTON_NEUTRAL, () -> Dialogs.accent(Dialogs.builder(context)
                    .setTitle(R.string.clear_blacklist)
                    .setMessage(R.string.do_you_want_to_clear_the_blacklist)
                    .setPositiveButton(R.string.clear_action, (d, which) -> {
                        BlacklistStore.getInstance(context).clear();
                        refreshBlacklistData();
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .create()).show());
            Dialogs.keepOpen(dialog, DialogInterface.BUTTON_NEGATIVE, () -> {
                BlacklistFolderChooserDialog chooser = BlacklistFolderChooserDialog.create();
                chooser.setCallback(BlacklistPreferenceDialog.this);
                chooser.show(getChildFragmentManager(), "FOLDER_CHOOSER");
            });
        });
    }

    private void refreshBlacklistData() {
        paths = BlacklistStore.getInstance(getContext()).getPaths();

        if (pathsAdapter != null) {
            pathsAdapter.clear();
            pathsAdapter.addAll(paths);
        }
    }

    @Override
    public void onFolderSelection(@NonNull BlacklistFolderChooserDialog folderChooserDialog, @NonNull File file) {
        BlacklistStore.getInstance(getContext()).addPath(file);
        refreshBlacklistData();
    }
}
