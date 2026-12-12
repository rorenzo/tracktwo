package com.poupa.vinylmusicplayer.preferences.themed;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceViewHolder;

import com.poupa.vinylmusicplayer.theme.ThemeStore;

/** Category of the settings with its title in the accent colour chosen by the user (PB-048) */
public class AccentPreferenceCategory extends PreferenceCategory {
    public AccentPreferenceCategory(@NonNull final Context context, final AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public void onBindViewHolder(@NonNull final PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        final TextView title = (TextView) holder.findViewById(android.R.id.title);
        if (title != null) {title.setTextColor(ThemeStore.accentColor(getContext()));}
    }
}
