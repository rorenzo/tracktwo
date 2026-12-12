package com.poupa.vinylmusicplayer.preferences;

import android.content.Context;
import android.util.AttributeSet;

import com.poupa.vinylmusicplayer.preferences.themed.SimpleDialogPreference;

/**
 * @author SC (soncaokim)
 */
public class SmartPlaylistPreference extends SimpleDialogPreference {
    public SmartPlaylistPreference(Context context) {
        super(context);
    }

    public SmartPlaylistPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public SmartPlaylistPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public SmartPlaylistPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }
}