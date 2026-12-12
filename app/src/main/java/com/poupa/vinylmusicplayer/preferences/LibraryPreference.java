package com.poupa.vinylmusicplayer.preferences;

import android.content.Context;
import android.util.AttributeSet;

import com.poupa.vinylmusicplayer.preferences.themed.SimpleDialogPreference;

public class LibraryPreference extends SimpleDialogPreference {
    public LibraryPreference(Context context) {
        super(context);
    }

    public LibraryPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public LibraryPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public LibraryPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }
}
