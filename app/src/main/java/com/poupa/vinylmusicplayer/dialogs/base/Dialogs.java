package com.poupa.vinylmusicplayer.dialogs.base;

import android.content.Context;
import android.content.DialogInterface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.widget.Button;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.theme.ThemeStore;

/**
 * Dialogs of Material Components with the accent colour of the user on their buttons, and a text field for the
 * dialogs that ask a name (PB-048: in place of the abandoned material-dialogs).
 */
public final class Dialogs {
    private Dialogs() {}

    @NonNull
    public static MaterialAlertDialogBuilder builder(@NonNull final Context context) {
        return new MaterialAlertDialogBuilder(context);
    }

    /**
     * @return the dialog, whose buttons take the accent colour when it shows; the show listener given here, if any,
     * runs after (a dialog has one show listener only)
     */
    @NonNull
    public static AlertDialog accent(@NonNull final AlertDialog dialog, @Nullable final DialogInterface.OnShowListener then) {
        dialog.setOnShowListener(d -> {
            final int accent = ThemeStore.accentColor(dialog.getContext());
            for (final int which : new int[]{DialogInterface.BUTTON_POSITIVE, DialogInterface.BUTTON_NEGATIVE, DialogInterface.BUTTON_NEUTRAL}) {
                final Button button = dialog.getButton(which);
                if (button != null) {button.setTextColor(accent);}
            }
            if (then != null) {then.onShow(d);}
        });
        return dialog;
    }

    @NonNull
    public static AlertDialog accent(@NonNull final AlertDialog dialog) {
        return accent(dialog, null);
    }

    /** The text field of a dialog that asks a name */
    public static final class TextInput {
        @NonNull public final TextInputLayout layout;
        @NonNull public final EditText editText;

        TextInput(@NonNull final TextInputLayout layout) {
            this.layout = layout;
            this.editText = layout.getEditText();
        }

        @NonNull
        public String text() {
            return editText.getText().toString();
        }

        /** The positive button is enabled only while the text, trimmed, is not empty */
        public void requireText(@NonNull final AlertDialog dialog) {
            final Runnable update = () -> {
                final Button positive = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
                if (positive != null) {positive.setEnabled(!text().trim().isEmpty());}
            };
            editText.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(final CharSequence s, final int start, final int count, final int after) {}

                @Override
                public void onTextChanged(final CharSequence s, final int start, final int before, final int count) {}

                @Override
                public void afterTextChanged(final Editable s) {
                    update.run();
                }
            });
            update.run();
        }
    }

    @NonNull
    public static TextInput textInput(@NonNull final Context context, @NonNull final CharSequence hint,
                                      @Nullable final CharSequence prefill, final int inputType) {
        final TextInputLayout layout = (TextInputLayout) LayoutInflater.from(context).inflate(R.layout.dialog_text_input, null, false);
        final TextInput input = new TextInput(layout);
        layout.setHint(hint);
        input.editText.setInputType(inputType);
        if (prefill != null) {
            input.editText.setText(prefill);
            input.editText.setSelection(prefill.length());
        }
        return input;
    }

    /** A dialog with an indeterminate progress bar, which the user cannot cancel (long tasks of the library) */
    @NonNull
    public static AlertDialog progress(@NonNull final Context context, @androidx.annotation.StringRes final int title) {
        return progress(context, title, true);
    }

    /**
     * A dialog with a progress bar, which the user cannot cancel; a determinate bar is found with
     * {@code dialog.findViewById(R.id.dialog_progress)} to set its maximum and progress
     */
    @NonNull
    public static AlertDialog progress(@NonNull final Context context, @androidx.annotation.StringRes final int title,
                                       final boolean indeterminate) {
        final com.google.android.material.progressindicator.LinearProgressIndicator bar =
                new com.google.android.material.progressindicator.LinearProgressIndicator(context);
        bar.setId(R.id.dialog_progress);
        bar.setIndeterminate(indeterminate);
        bar.setIndicatorColor(ThemeStore.accentColor(context));
        final android.widget.FrameLayout frame = new android.widget.FrameLayout(context);
        final int margin = context.getResources().getDimensionPixelSize(R.dimen.md_dialog_frame_margin);
        frame.setPadding(margin, margin / 2, margin, margin / 2);
        frame.addView(bar);
        final AlertDialog dialog = accent(builder(context).setTitle(title).setView(frame).create());
        dialog.setCancelable(false);
        return dialog;
    }

    /**
     * Makes a button run its action without closing the dialog (an AlertDialog closes on every button otherwise);
     * to be called once the dialog shows, when the buttons exist
     */
    public static void keepOpen(@NonNull final AlertDialog dialog, final int which, @NonNull final Runnable action) {
        final Button button = dialog.getButton(which);
        if (button != null) {button.setOnClickListener(v -> action.run());}
    }
}
