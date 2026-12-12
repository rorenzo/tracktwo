package com.poupa.vinylmusicplayer.preferences;

import android.content.Context;
import android.util.AttributeSet;

import com.poupa.vinylmusicplayer.preferences.themed.SimpleDialogPreference;

public class PreAmpPreference extends SimpleDialogPreference {
  public PreAmpPreference(Context context) {
    super(context);
  }

  public PreAmpPreference(Context context, AttributeSet attrs) {
    super(context, attrs);
  }

  public PreAmpPreference(Context context, AttributeSet attrs, int defStyleAttr) {
    super(context, attrs, defStyleAttr);
  }

  public PreAmpPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
    super(context, attrs, defStyleAttr, defStyleRes);
  }
}
