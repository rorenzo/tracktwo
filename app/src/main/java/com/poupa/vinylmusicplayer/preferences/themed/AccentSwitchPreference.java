package com.poupa.vinylmusicplayer.preferences.themed;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
import androidx.preference.PreferenceViewHolder;
import androidx.preference.SwitchPreferenceCompat;

import com.poupa.vinylmusicplayer.theme.ColorUtil;
import com.poupa.vinylmusicplayer.theme.ThemeStore;

/** Switch of the settings in the accent colour chosen by the user, when on (PB-048) */
public class AccentSwitchPreference extends SwitchPreferenceCompat {
    public AccentSwitchPreference(@NonNull final Context context, final AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public void onBindViewHolder(@NonNull final PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        final View widget = holder.findViewById(androidx.preference.R.id.switchWidget);
        if (widget instanceof SwitchCompat) {
            final SwitchCompat switchView = (SwitchCompat) widget;
            final int accent = ThemeStore.accentColor(getContext());
            final int[][] states = {{android.R.attr.state_checked}, {}};
            final int thumbOff = switchView.getThumbTintList() != null ? switchView.getThumbTintList().getDefaultColor() : 0xFFECECEC;
            final int trackOff = switchView.getTrackTintList() != null ? switchView.getTrackTintList().getDefaultColor() : 0x61000000;
            switchView.setThumbTintList(new ColorStateList(states, new int[]{accent, thumbOff}));
            switchView.setTrackTintList(new ColorStateList(states, new int[]{ColorUtil.withAlpha(accent, 0.5f), trackOff}));
        }
    }
}
