package com.poupa.vinylmusicplayer.preferences.themed;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.poupa.vinylmusicplayer.R;

/** A colour of the theme in the settings, shown as a circle with a border (PB-048, in place of ATEColorPreference) */
public class ColorPreference extends Preference {
    @ColorInt private int color;
    @ColorInt private int border;

    public ColorPreference(@NonNull final Context context, final AttributeSet attrs) {
        super(context, attrs);
        setWidgetLayoutResource(R.layout.preference_widget_color);
        setPersistent(false);
    }

    public void setColor(@ColorInt final int color, @ColorInt final int border) {
        this.color = color;
        this.border = border;
        notifyChanged();
    }

    @Override
    public void onBindViewHolder(@NonNull final PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        final View circle = holder.findViewById(R.id.color_circle);
        if (circle == null) {return;}
        final GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(color);
        shape.setStroke((int) (2 * getContext().getResources().getDisplayMetrics().density), border);
        circle.setBackground(shape);
    }
}
