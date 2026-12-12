package com.poupa.vinylmusicplayer.dialogs;

import android.content.Context;
import android.content.DialogInterface;
import android.text.method.LinkMovementMethod;
import android.view.LayoutInflater;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.UiThread;
import androidx.appcompat.app.AlertDialog;
import androidx.core.text.HtmlCompat;
import androidx.core.widget.NestedScrollView;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.dialogs.base.Dialogs;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * A dialog showing Markdown: changelog, licences, biographies and descriptions from Wikipedia (PB-048: an
 * AlertDialog of Material Components in place of material-dialogs).
 *
 * @author SC (soncaokim)
 */
public class MarkdownViewDialog {
    private final AlertDialog dialog;
    private final TextView markdownView;

    protected MarkdownViewDialog(@NonNull final Builder builder) {
        final Context context = builder.context;
        markdownView = (TextView) LayoutInflater.from(context).inflate(R.layout.dialog_markdown_view, null, false);
        final NestedScrollView scroll = new NestedScrollView(context);
        scroll.addView(markdownView);
        dialog = Dialogs.accent(Dialogs.builder(context)
                .setTitle(builder.title)
                .setView(scroll)
                .setPositiveButton(android.R.string.ok, null)
                .create());
    }

    public MarkdownViewDialog setMarkdownContent(@NonNull final Context context, @NonNull final String content) {
        markdownView.setText(HtmlCompat.fromHtml(MarkdownRenderer.toHtml(content), HtmlCompat.FROM_HTML_MODE_COMPACT));
        markdownView.setMovementMethod(LinkMovementMethod.getInstance());
        return this;
    }

    public MarkdownViewDialog setMarkdownContentFromAsset(@NonNull final Context context, @NonNull final String assetName) {
        final String content = loadFileFromAssets(context, assetName);
        return setMarkdownContent(context, content);
    }

    public void show() {
        dialog.show();
    }

    public void dismiss() {
        dialog.dismiss();
    }

    public boolean isShowing() {
        return dialog.isShowing();
    }

    public void setOnDismissListener(@Nullable final DialogInterface.OnDismissListener listener) {
        dialog.setOnDismissListener(listener);
    }

    @NonNull
    private String loadFileFromAssets(@NonNull final Context context, @NonNull final String name) {
        StringBuilder buf = new StringBuilder();
        try {
            InputStream json = context.getAssets().open(name);
            BufferedReader in = new BufferedReader(new InputStreamReader(json, StandardCharsets.UTF_8));
            String str;
            while ((str = in.readLine()) != null) {
                buf.append(str);
                buf.append('\n');
            }
            in.close();
        }
        catch (IOException ioe) {
            buf.append("Unable to load ").append(name)
                .append("\n\n")
                .append(ioe.getLocalizedMessage());
        }
        return buf.toString();
    }

    public static class Builder {
        final Context context;
        @Nullable CharSequence title;

        public Builder(@NonNull Context context) {
            this.context = context;
        }

        @NonNull
        public Context getContext() {
            return context;
        }

        public Builder title(@NonNull final CharSequence title) {
            this.title = title;
            return this;
        }

        @UiThread
        public MarkdownViewDialog build() {
            return new MarkdownViewDialog(this);
        }

        @UiThread
        public MarkdownViewDialog show() {
            final MarkdownViewDialog dialog = build();
            dialog.show();
            return dialog;
        }
    }
}
