package com.poupa.vinylmusicplayer.views;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;

import androidx.annotation.NonNull;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.poupa.vinylmusicplayer.theme.ATHUtil;
import com.poupa.vinylmusicplayer.theme.ThemeStore;

/** Check box in the accent colour chosen by the user, when checked (PB-048, in place of ATECheckBox) */
public class AccentCheckBox extends MaterialCheckBox {
    public AccentCheckBox(@NonNull final Context context, final AttributeSet attrs) {
        super(context, attrs);
        final int unchecked = ATHUtil.resolveColor(context, androidx.appcompat.R.attr.colorControlNormal);
        setButtonTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{ThemeStore.accentColor(context), unchecked}));
    }
}
