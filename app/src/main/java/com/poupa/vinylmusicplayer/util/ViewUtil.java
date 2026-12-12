package com.poupa.vinylmusicplayer.util;

import android.animation.Animator;
import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.kabouzeid.appthemehelper.util.ATHUtil;
import com.kabouzeid.appthemehelper.util.ColorUtil;
import com.kabouzeid.appthemehelper.util.MaterialValueHelper;
import com.poupa.vinylmusicplayer.R;

import me.zhanghai.android.fastscroll.FastScrollerBuilder;
import me.zhanghai.android.fastscroll.PopupStyles;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
public class ViewUtil {

    public final static int VINYL_MUSIC_PLAYER_ANIM_TIME = 1000;
    public final static ImageView.ScaleType VINYL_ALBUM_ART_SCALE_TYPE = ImageView.ScaleType.CENTER_CROP;

    public static Animator createBackgroundColorTransition(final View v, @ColorInt final int startColor, @ColorInt final int endColor) {
        return createColorAnimator(v, "backgroundColor", startColor, endColor);
    }

    public static Animator createTextColorTransition(final TextView v, @ColorInt final int startColor, @ColorInt final int endColor) {
        return createColorAnimator(v, "textColor", startColor, endColor);
    }

    private static Animator createColorAnimator(Object target, String propertyName, @ColorInt int startColor, @ColorInt int endColor) {
        ObjectAnimator animator;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            animator = ObjectAnimator.ofArgb(target, propertyName, startColor, endColor);
        } else {
            animator = ObjectAnimator.ofInt(target, propertyName, startColor, endColor);
            animator.setEvaluator(new ArgbEvaluator());
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            animator.setInterpolator(new PathInterpolator(0.4f, 0f, 1f, 1f));
        }
        animator.setDuration(VINYL_MUSIC_PLAYER_ANIM_TIME);
        return animator;
    }

    public static boolean hitTest(View v, int x, int y) {
        final int tx = (int) (v.getTranslationX() + 0.5f);
        final int ty = (int) (v.getTranslationY() + 0.5f);
        final int left = v.getLeft() + tx;
        final int right = v.getRight() + tx;
        final int top = v.getTop() + ty;
        final int bottom = v.getBottom() + ty;

        return (x >= left) && (x <= right) && (y >= top) && (y <= bottom);
    }

    /**
     * Adds the fast scroller to a list, in the accent colour, with the letter of the adapter in the popup when it
     * provides one (PB-048: zhanghai fastscroll in place of the abandoned RecyclerView-FastScroll). Called once per list
     */
    public static void setUpFastScrollRecyclerViewColor(@NonNull Context context, @NonNull RecyclerView recyclerView, int accentColor) {
        final Drawable thumb = DrawableCompat.wrap(ContextCompat.getDrawable(context, me.zhanghai.android.fastscroll.R.drawable.afs_md2_thumb).mutate());
        DrawableCompat.setTint(thumb, accentColor);
        final Drawable track = DrawableCompat.wrap(ContextCompat.getDrawable(context, me.zhanghai.android.fastscroll.R.drawable.afs_md2_track).mutate());
        DrawableCompat.setTint(track, ColorUtil.withAlpha(ATHUtil.resolveColor(context, R.attr.colorControlNormal), 0.12f));
        final int popupText = MaterialValueHelper.getPrimaryTextColor(context, ColorUtil.isColorLight(accentColor));
        new FastScrollerBuilder(recyclerView)
                .useMd2Style()
                .setThumbDrawable(thumb)
                .setTrackDrawable(track)
                .setPopupStyle(popup -> {
                    PopupStyles.MD2.accept(popup);
                    popup.setBackgroundTintList(ColorStateList.valueOf(accentColor));
                    popup.setTextColor(popupText);
                })
                .build();
    }

    public static float convertDpToPixel(float dp, Resources resources) {
        DisplayMetrics metrics = resources.getDisplayMetrics();
        return dp * metrics.density;
    }
}
