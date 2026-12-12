package com.poupa.vinylmusicplayer.theme;

import android.content.res.ColorStateList;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

import com.google.android.material.navigation.NavigationView;

/** Colours of the items of the drawer: the checked one in the selected colour (PB-048) */
public final class NavigationViewUtil {
    private NavigationViewUtil() {}

    private static ColorStateList checkedOrNot(@ColorInt final int normal, @ColorInt final int selected) {
        return new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{selected, normal});
    }

    public static void setItemIconColors(@NonNull final NavigationView view, @ColorInt final int normal, @ColorInt final int selected) {
        view.setItemIconTintList(checkedOrNot(normal, selected));
    }

    public static void setItemTextColors(@NonNull final NavigationView view, @ColorInt final int normal, @ColorInt final int selected) {
        view.setItemTextColor(checkedOrNot(normal, selected));
    }
}
