package com.poupa.vinylmusicplayer.theme;

import android.content.Context;
import android.content.res.TypedArray;

import androidx.annotation.AttrRes;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

/** Colours of the current theme (PB-048) */
public final class ATHUtil {
    private ATHUtil() {}

    @ColorInt
    public static int resolveColor(@NonNull final Context context, @AttrRes final int attr) {
        return resolveColor(context, attr, 0);
    }

    @ColorInt
    public static int resolveColor(@NonNull final Context context, @AttrRes final int attr, @ColorInt final int fallback) {
        final TypedArray a = context.getTheme().obtainStyledAttributes(new int[]{attr});
        try {
            return a.getColor(0, fallback);
        } finally {
            a.recycle();
        }
    }

    public static boolean isWindowBackgroundDark(@NonNull final Context context) {
        return !ColorUtil.isColorLight(resolveColor(context, android.R.attr.windowBackground));
    }
}
