package com.poupa.vinylmusicplayer.theme;

import android.app.Activity;
import android.app.ActivityManager;
import android.graphics.Color;
import android.os.Build;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

/** Colours of the window outside the content: recents and navigation bar (PB-048) */
public final class ATH {
    private ATH() {}

    /** The recents screen shows the task with an opaque colour */
    @SuppressWarnings("deprecation")
    public static void setTaskDescriptionColor(@NonNull final Activity activity, @ColorInt final int color) {
        final int opaque = color | 0xFF000000;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.setTaskDescription(new ActivityManager.TaskDescription.Builder().setPrimaryColor(opaque).build());
        } else {
            activity.setTaskDescription(new ActivityManager.TaskDescription(null, null, opaque));
        }
    }

    /** Ignored by the system from Android 15 (edge to edge): the activities paint a view behind the bar as well */
    @SuppressWarnings("deprecation")
    public static void setNavigationbarColor(@NonNull final Activity activity, @ColorInt final int color) {
        activity.getWindow().setNavigationBarColor(color == 0 ? Color.BLACK : color);
    }
}
