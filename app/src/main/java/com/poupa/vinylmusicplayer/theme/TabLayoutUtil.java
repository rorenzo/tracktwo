package com.poupa.vinylmusicplayer.theme;

import android.content.res.ColorStateList;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;

import com.google.android.material.tabs.TabLayout;

/** Icon colours of the tabs: the selected one in the selected colour (PB-048) */
public final class TabLayoutUtil {
    private TabLayoutUtil() {}

    public static void setTabIconColors(@Nullable final TabLayout tabs, @ColorInt final int normal, @ColorInt final int selected) {
        if (tabs == null) {return;}
        tabs.setTabIconTint(new ColorStateList(new int[][]{{android.R.attr.state_selected}, {}}, new int[]{selected, normal}));
    }
}
