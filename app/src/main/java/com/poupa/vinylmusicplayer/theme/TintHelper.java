package com.poupa.vinylmusicplayer.theme;

import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.drawable.DrawableCompat;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

/** Tints of drawables and of the floating buttons (PB-048) */
public final class TintHelper {
    private TintHelper() {}

    /** @return a tinted copy of the drawable; the original, shared by other views, is not changed */
    @Nullable
    public static Drawable createTintedDrawable(@Nullable final Drawable drawable, @ColorInt final int color) {
        if (drawable == null) {return null;}
        final Drawable tinted = DrawableCompat.wrap(drawable.mutate());
        DrawableCompat.setTint(tinted, color);
        return tinted;
    }

    /**
     * Background of a floating button in the colour, icon readable on it (TrackTwo uses this only for its floating
     * buttons; other views keep the colours of the theme)
     */
    public static void setTintAuto(@NonNull final View view, @ColorInt final int color, final boolean background) {
        if (view instanceof FloatingActionButton) {
            final FloatingActionButton fab = (FloatingActionButton) view;
            fab.setBackgroundTintList(ColorStateList.valueOf(color));
            fab.setRippleColor(ColorUtil.isColorLight(color) ? 0x33000000 : 0x33FFFFFF);
            fab.setImageTintList(ColorStateList.valueOf(MaterialValueHelper.getPrimaryTextColor(view.getContext(), ColorUtil.isColorLight(color))));
        } else if (background) {
            view.setBackgroundTintList(ColorStateList.valueOf(color));
        }
    }
}
