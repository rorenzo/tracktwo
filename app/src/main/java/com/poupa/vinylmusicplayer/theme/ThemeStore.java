package com.poupa.vinylmusicplayer.theme;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.poupa.vinylmusicplayer.R;

/**
 * Primary and accent colours chosen by the user, and whether the navigation bar takes the primary colour.
 *
 * Kept in their own preferences file, read on every use (they change only from the settings). A change is marked
 * with a time, so that the activities created before it recreate themselves when they come back (ThemedActivity).
 */
public final class ThemeStore {
    private static final String PREFS = "tracktwo_theme";
    private static final String KEY_PRIMARY = "primary_color";
    private static final String KEY_ACCENT = "accent_color";
    private static final String KEY_COLORED_NAVIGATION_BAR = "colored_navigation_bar";
    private static final String KEY_CONFIGURED_VERSION = "configured_version";
    private static final String KEY_CHANGED_AT = "changed_at";

    private final SharedPreferences.Editor editor;
    private final Context context;

    private ThemeStore(@NonNull final Context context) {
        this.context = context;
        editor = prefs(context).edit();
    }

    @NonNull
    private static SharedPreferences prefs(@NonNull final Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** @return an editor; nothing changes until {@link #commit()} */
    @NonNull
    public static ThemeStore editTheme(@NonNull final Context context) {
        return new ThemeStore(context);
    }

    @NonNull
    public ThemeStore primaryColor(@ColorInt final int color) {
        editor.putInt(KEY_PRIMARY, color);
        return this;
    }

    @NonNull
    public ThemeStore primaryColorRes(@ColorRes final int color) {
        return primaryColor(ContextCompat.getColor(context, color));
    }

    @NonNull
    public ThemeStore accentColor(@ColorInt final int color) {
        editor.putInt(KEY_ACCENT, color);
        return this;
    }

    @NonNull
    public ThemeStore accentColorRes(@ColorRes final int color) {
        return accentColor(ContextCompat.getColor(context, color));
    }

    @NonNull
    public ThemeStore coloredNavigationBar(final boolean colored) {
        editor.putBoolean(KEY_COLORED_NAVIGATION_BAR, colored);
        return this;
    }

    /** Stores the changes and marks them, so that the open screens take them */
    public void commit() {
        editor.putLong(KEY_CHANGED_AT, System.currentTimeMillis()).commit();
    }

    /** Marks the colours as changed without changing them (e.g. after the light/dark theme changed) */
    public static void markChanged(@NonNull final Context context) {
        prefs(context).edit().putLong(KEY_CHANGED_AT, System.currentTimeMillis()).apply();
    }

    /** @return the time of the last change, to compare with the creation of an activity */
    static long changedAt(@NonNull final Context context) {
        return prefs(context).getLong(KEY_CHANGED_AT, 0L);
    }

    @ColorInt
    public static int primaryColor(@NonNull final Context context) {
        return prefs(context).getInt(KEY_PRIMARY, ATHUtil.resolveColor(context, androidx.appcompat.R.attr.colorPrimary, Color.parseColor("#455A64")));
    }

    @ColorInt
    public static int accentColor(@NonNull final Context context) {
        return prefs(context).getInt(KEY_ACCENT, ATHUtil.resolveColor(context, androidx.appcompat.R.attr.colorAccent, Color.parseColor("#263238")));
    }

    /** @return the colour of the navigation bar when it takes the primary colour */
    @ColorInt
    public static int navigationBarColor(@NonNull final Context context) {
        return primaryColor(context);
    }

    public static boolean coloredNavigationBar(@NonNull final Context context) {
        return prefs(context).getBoolean(KEY_COLORED_NAVIGATION_BAR, false);
    }

    @ColorInt
    public static int textColorPrimary(@NonNull final Context context) {
        return ATHUtil.resolveColor(context, android.R.attr.textColorPrimary);
    }

    @ColorInt
    public static int textColorSecondary(@NonNull final Context context) {
        return ATHUtil.resolveColor(context, android.R.attr.textColorSecondary);
    }

    /**
     * @return whether the colours were set for this version of the defaults; the first call for a version records it,
     * so that the caller sets the defaults once
     */
    public static boolean isConfigured(@NonNull final Context context, final int version) {
        final SharedPreferences prefs = prefs(context);
        if (prefs.getInt(KEY_CONFIGURED_VERSION, -1) >= version) {return true;}
        prefs.edit().putInt(KEY_CONFIGURED_VERSION, version).commit();
        return false;
    }

    /** The defaults of a new installation: kept here so that App and the settings agree */
    public static final int DEFAULT_PRIMARY = R.color.md_indigo_500;
    public static final int DEFAULT_ACCENT = R.color.md_pink_A400;
}
