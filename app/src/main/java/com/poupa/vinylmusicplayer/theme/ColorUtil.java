package com.poupa.vinylmusicplayer.theme;

import android.graphics.Color;

import androidx.annotation.ColorInt;
import androidx.annotation.FloatRange;

/** Colour arithmetic used by the theme (PB-048) */
public final class ColorUtil {
    private ColorUtil() {}

    /**
     * @return whether text on this colour should be dark: perceived brightness (ITU-R BT.601 weights) above 60%,
     * the threshold the screens of Vinyl were designed with
     */
    public static boolean isColorLight(@ColorInt final int color) {
        final double brightness = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255;
        return brightness > 0.6;
    }

    /** @return the colour with its brightness (HSV value) lowered by 10%, alpha kept */
    @ColorInt
    public static int darkenColor(@ColorInt final int color) {
        final float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[2] *= 0.9f;
        return (Color.alpha(color) << 24) | (Color.HSVToColor(hsv) & 0x00FFFFFF);
    }

    /** @return the colour with the given opacity */
    @ColorInt
    public static int withAlpha(@ColorInt final int color, @FloatRange(from = 0.0, to = 1.0) final float alpha) {
        final int a = Math.min(255, Math.max(0, (int) (alpha * 255)));
        return (a << 24) | (color & 0x00FFFFFF);
    }
}
