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
        // The settings have no icons and none of them reserves the space for one: the title of the category
        // aligned with an icon that is not there stood out from its entries (ATEPreferenceCategory did the same)
        setIconSpaceReserved(false);
    }

    @Override
    public void onBindViewHolder(@NonNull final PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        final TextView title = (TextView) holder.findViewById(android.R.id.title);
        if (title != null) {title.setTextColor(ThemeStore.accentColor(getContext()));}
    }
}
