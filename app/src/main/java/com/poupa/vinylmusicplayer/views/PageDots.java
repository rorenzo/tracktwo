package com.poupa.vinylmusicplayer.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

/**
 * Dots of the pages of a pager, the current one filled (PB-048: in place of InkPageIndicator of the abandoned
 * material-intro). Driven by the pager callbacks with {@link #setPosition}: the filled dot slides with the swipe.
 */
public class PageDots extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float diameter;
    private final float gap;
    private int count;
    private float position;
    @ColorInt private int color = 0xFFFFFFFF;

    public PageDots(@NonNull final Context context, @Nullable final AttributeSet attrs) {
        super(context, attrs);
        final float density = context.getResources().getDisplayMetrics().density;
        diameter = 8 * density;
        gap = 8 * density;
    }

    public void setCount(final int count) {
        this.count = count;
        requestLayout();
        invalidate();
    }

    /** @param position page, plus the fraction of the swipe toward the next one */
    public void setPosition(final float position) {
        this.position = position;
        invalidate();
    }

    public void setColor(@ColorInt final int color) {
        this.color = color;
        invalidate();
    }

    @Override
    protected void onMeasure(final int widthMeasureSpec, final int heightMeasureSpec) {
        final int width = (int) (getPaddingLeft() + getPaddingRight() + Math.max(0, count * diameter + (count - 1) * gap));
        final int height = (int) (getPaddingTop() + getPaddingBottom() + diameter);
        setMeasuredDimension(resolveSize(width, widthMeasureSpec), resolveSize(height, heightMeasureSpec));
    }

    @Override
    protected void onDraw(@NonNull final Canvas canvas) {
        if (count == 0) {return;}
        final float total = count * diameter + (count - 1) * gap;
        final float left = getPaddingLeft() + (getWidth() - getPaddingLeft() - getPaddingRight() - total) / 2f;
        final float cy = getPaddingTop() + diameter / 2f;
        final float radius = diameter / 2f;
        paint.setColor(ColorUtils.setAlphaComponent(color, 0x60));
        for (int i = 0; i < count; i++) {
            canvas.drawCircle(left + radius + i * (diameter + gap), cy, radius, paint);
        }
        paint.setColor(color);
        canvas.drawCircle(left + radius + position * (diameter + gap), cy, radius, paint);
    }
}
