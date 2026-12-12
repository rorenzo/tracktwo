package com.poupa.vinylmusicplayer.preferences.themed;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.preference.DialogPreference;

/**
 * A preference that opens its own dialog, created by the settings screen (SettingsActivity.onCreatePreferenceDialog)
 * (PB-048, in place of ATEDialogPreference)
 */
public class SimpleDialogPreference extends DialogPreference {
    public SimpleDialogPreference(@NonNull final Context context) {
        super(context);
    }

    public SimpleDialogPreference(@NonNull final Context context, final AttributeSet attrs) {
        super(context, attrs);
    }

    public SimpleDialogPreference(@NonNull final Context context, final AttributeSet attrs, final int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public SimpleDialogPreference(@NonNull final Context context, final AttributeSet attrs, final int defStyleAttr, final int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }
}
