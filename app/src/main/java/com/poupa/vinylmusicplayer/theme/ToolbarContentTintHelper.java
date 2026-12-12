package com.poupa.vinylmusicplayer.theme;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;

/**
 * Colours of the content of a toolbar (title, subtitle, navigation, menu icons, overflow) readable on its
 * background (PB-048). Without reflection on the internals of AppCompat, unlike the library used before: the
 * check boxes of the overflow menu follow the theme.
 */
public final class ToolbarContentTintHelper {
    private ToolbarContentTintHelper() {}

    @ColorInt
    public static int toolbarContentColor(@NonNull final Context context, @ColorInt final int toolbarColor) {
        return ColorUtil.isColorLight(toolbarColor) ? toolbarSubtitleColor(context, toolbarColor) : toolbarTitleColor(context, toolbarColor);
    }

    @ColorInt
    public static int toolbarSubtitleColor(@NonNull final Context context, @ColorInt final int toolbarColor) {
        return MaterialValueHelper.getSecondaryTextColor(context, ColorUtil.isColorLight(toolbarColor));
    }

    @ColorInt
    public static int toolbarTitleColor(@NonNull final Context context, @ColorInt final int toolbarColor) {
        return MaterialValueHelper.getPrimaryTextColor(context, ColorUtil.isColorLight(toolbarColor));
    }

    /** Title, subtitle, navigation icon, menu icons and overflow icon in the colours readable on the toolbar */
    public static void handleOnCreateOptionsMenu(@NonNull final Context context, @Nullable final Toolbar toolbar,
                                                 @Nullable final Menu menu, @ColorInt final int toolbarColor) {
        if (toolbar == null) {return;}
        final int content = toolbarContentColor(context, toolbarColor);
        toolbar.setTitleTextColor(toolbarTitleColor(context, toolbarColor));
        toolbar.setSubtitleTextColor(toolbarSubtitleColor(context, toolbarColor));
        if (toolbar.getNavigationIcon() != null) {
            toolbar.setNavigationIcon(TintHelper.createTintedDrawable(toolbar.getNavigationIcon(), content));
        }
        tintMenu((menu != null) ? menu : toolbar.getMenu(), content);
        final Drawable overflow = toolbar.getOverflowIcon();
        if (overflow != null) {toolbar.setOverflowIcon(TintHelper.createTintedDrawable(overflow, content));}
    }

    /** Nothing more to do before the menu shows: kept for the callers */
    public static void handleOnPrepareOptionsMenu(@Nullable final Activity activity, @Nullable final Toolbar toolbar) {}

    private static void tintMenu(@NonNull final Menu menu, @ColorInt final int color) {
        for (int i = 0; i < menu.size(); i++) {
            final MenuItem item = menu.getItem(i);
            if (item.getIcon() != null) {item.setIcon(TintHelper.createTintedDrawable(item.getIcon(), color));}
        }
    }
}
