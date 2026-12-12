package com.poupa.vinylmusicplayer.preferences;

import android.content.Context;
import android.util.AttributeSet;

import com.poupa.vinylmusicplayer.preferences.themed.SimpleDialogPreference;

/**
 * @author Andreas Lechner
 */
public class ExportSettingsPreference extends SimpleDialogPreference {
    public ExportSettingsPreference(Context context) {
        super(context);
    }

    public ExportSettingsPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public ExportSettingsPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public ExportSettingsPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }
}