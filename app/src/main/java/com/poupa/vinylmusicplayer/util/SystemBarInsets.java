package com.poupa.vinylmusicplayer.util;

import android.app.Activity;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Edge to edge (PB-014), for the activities that do not derive from AbsThemeActivity (intro screens of the
 * material-intro library): their content keeps clear of the navigation bar and of the cutouts on the sides,
 * the library already drawing under the status bar.
 */
public final class SystemBarInsets {
    private SystemBarInsets() {}

    public static void keepContentClearOfNavigationBar(@NonNull final Activity activity) {
        final View content = activity.findViewById(android.R.id.content);
        if (content == null) {return;}
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            final Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets.inset(bars.left, 0, bars.right, bars.bottom);
        });
        ViewCompat.requestApplyInsets(content);
    }
}
