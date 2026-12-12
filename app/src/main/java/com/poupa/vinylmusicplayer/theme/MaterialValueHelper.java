package com.poupa.vinylmusicplayer.theme;

import android.content.Context;

import androidx.annotation.ColorInt;
import androidx.core.content.ContextCompat;

/**
 * Text colours of Material Design on a background: "dark" means dark text, for a light background (PB-048).
 * The values are the text colours of AppCompat, as before.
 */
public final class MaterialValueHelper {
    private MaterialValueHelper() {}

    @ColorInt
    public static int getPrimaryTextColor(final Context context, final boolean dark) {
        return ContextCompat.getColor(context, dark ? androidx.appcompat.R.color.primary_text_default_material_light
                : androidx.appcompat.R.color.primary_text_default_material_dark);
    }

    @ColorInt
    public static int getSecondaryTextColor(final Context context, final boolean dark) {
        return ContextCompat.getColor(context, dark ? androidx.appcompat.R.color.secondary_text_default_material_light
                : androidx.appcompat.R.color.secondary_text_default_material_dark);
    }

    @ColorInt
    public static int getPrimaryDisabledTextColor(final Context context, final boolean dark) {
        return ContextCompat.getColor(context, dark ? androidx.appcompat.R.color.primary_text_disabled_material_light
                : androidx.appcompat.R.color.primary_text_disabled_material_dark);
    }

    @ColorInt
    public static int getSecondaryDisabledTextColor(final Context context, final boolean dark) {
        return ContextCompat.getColor(context, dark ? androidx.appcompat.R.color.secondary_text_disabled_material_light
                : androidx.appcompat.R.color.secondary_text_disabled_material_dark);
    }
}
