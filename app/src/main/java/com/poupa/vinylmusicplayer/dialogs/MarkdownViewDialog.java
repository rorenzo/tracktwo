package com.poupa.vinylmusicplayer.dialogs;

import android.content.Context;
import android.text.method.LinkMovementMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.UiThread;
import androidx.core.text.HtmlCompat;

import com.afollestad.materialdialogs.MaterialDialog;
import com.poupa.vinylmusicplayer.R;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * @author SC (soncaokim)
 */
public class MarkdownViewDialog extends MaterialDialog {
    private String markdownContent;

    protected MarkdownViewDialog(Builder builder) {
        super(builder);
    }

    public MarkdownViewDialog setMarkdownContent(@NonNull final Context context, @NonNull final String content) {
        markdownContent = content;

        if (isShowing()) {
            final TextView markdownView = getCustomView().findViewById(R.id.markdown_view);
            markdownView.setText(HtmlCompat.fromHtml(MarkdownRenderer.toHtml(markdownContent), HtmlCompat.FROM_HTML_MODE_COMPACT));
            markdownView.setMovementMethod(LinkMovementMethod.getInstance());
        } else {
            setOnShowListener(dialog -> ((MarkdownViewDialog)dialog).setMarkdownContent(context, markdownContent));
        }

        return this;
    }

    public MarkdownViewDialog setMarkdownContentFromAsset(@NonNull final Context context, @NonNull final String assetName) {
        final String content = loadFileFromAssets(context, assetName);
        return setMarkdownContent(context, content);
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

    public static class Builder extends MaterialDialog.Builder {
        public Builder(@NonNull Context context) {
            super(context);
        }

        @Override
        public Builder title(@NonNull final CharSequence title) {
            super.title(title);
            return this;
        }

        @Override
        @UiThread
        public MarkdownViewDialog build() {
            final View customView = LayoutInflater.from(context).inflate(R.layout.dialog_markdown_view, null);
            customView(customView, true);
            positiveText(android.R.string.ok);

            return new MarkdownViewDialog(this);
        }
    }
}
