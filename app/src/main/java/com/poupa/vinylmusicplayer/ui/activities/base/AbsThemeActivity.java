package com.poupa.vinylmusicplayer.ui.activities.base;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.poupa.vinylmusicplayer.theme.ATH;
import com.poupa.vinylmusicplayer.theme.ThemeStore;
import com.poupa.vinylmusicplayer.theme.ThemedActivity;
import com.poupa.vinylmusicplayer.theme.ColorUtil;
import com.afollestad.materialdialogs.internal.ThemeSingleton;
import com.poupa.vinylmusicplayer.theme.ATHUtil;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.util.OopsHandler;
import com.poupa.vinylmusicplayer.util.PreferenceUtil;
import com.poupa.vinylmusicplayer.util.Util;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */

public abstract class AbsThemeActivity extends ThemedActivity {
    /**
     * Painted behind the navigation bar: from Android 15 the window no longer paints the system bars
     * (edge to edge), see {@link #applySystemBarInsets()}
     */
    @Nullable
    private View navigationBarBackground;
    @ColorInt
    private int navigationBarColor = Color.BLACK;

    /**
     * Back (PB-015): from Android 16 the system no longer calls onBackPressed(). The activities override
     * {@link #handleBackPress()} to close what is open (player panel, drawer, selection); otherwise the
     * default behaviour applies.
     */
    private final OnBackPressedCallback backCallback = new OnBackPressedCallback(true) {
        @Override
        public void handleOnBackPressed() {
            if (handleBackPress()) {return;}
            setEnabled(false);
            getOnBackPressedDispatcher().onBackPressed();
            setEnabled(true);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Thread.setDefaultUncaughtExceptionHandler(new OopsHandler(this));

        setTheme(PreferenceUtil.getInstance().getGeneralTheme());
        // Edge to edge on every version (PB-014): mandatory from Android 15, the same layout everywhere else
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        updateDialogColors();
        getOnBackPressedDispatcher().addCallback(this, backCallback);
    }

    /** Colours of the dialogs of material-dialogs from the theme and the accent of the user */
    private void updateDialogColors() {
        final ThemeSingleton md = ThemeSingleton.get();
        md.titleColor = ThemeStore.textColorPrimary(this);
        md.contentColor = ThemeStore.textColorSecondary(this);
        md.itemColor = md.titleColor;
        md.widgetColor = ThemeStore.accentColor(this);
        md.linkColor = ColorStateList.valueOf(md.widgetColor);
        md.positiveColor = ColorStateList.valueOf(md.widgetColor);
        md.neutralColor = ColorStateList.valueOf(md.widgetColor);
        md.negativeColor = ColorStateList.valueOf(md.widgetColor);
        md.darkTheme = ATHUtil.isWindowBackgroundDark(this);
    }

    @Override
    protected void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        applySystemBarInsets();
    }

    /**
     * @return true if the back action has been handled (something was closed), false for the default behaviour
     */
    public boolean handleBackPress() {
        return false;
    }

    /**
     * The layouts handle the top inset themselves (StatusBarView, fitsSystemWindows), as they always did to
     * draw under the status bar. The content keeps clear of the navigation bar and of the cutouts on the sides,
     * as it did before edge to edge; a view of the navigation bar colour is painted behind the navigation bar.
     */
    private void applySystemBarInsets() {
        final View content = findViewById(android.R.id.content);
        final ViewGroup decor = (ViewGroup) getWindow().getDecorView();
        if ((content == null) || (navigationBarBackground != null)) {return;}

        navigationBarBackground = new View(this);
        navigationBarBackground.setBackgroundColor(navigationBarColor);
        decor.addView(navigationBarBackground, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.BOTTOM));

        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            final Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, 0, bars.right, bars.bottom);
            final ViewGroup.LayoutParams lp = navigationBarBackground.getLayoutParams();
            if (lp.height != bars.bottom) {
                lp.height = bars.bottom;
                navigationBarBackground.setLayoutParams(lp);
            }
            // The children only get what is left: the top, for their status bar views
            return insets.inset(bars.left, 0, bars.right, bars.bottom);
        });
        ViewCompat.requestApplyInsets(content);
    }

    @Override
    protected void onDestroy() {
        Thread.setDefaultUncaughtExceptionHandler(null);
        super.onDestroy();
    }

    protected void setDrawUnderStatusbar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
            Util.setAllowDrawUnderStatusBar(getWindow());
        else Util.setStatusBarTranslucent(getWindow());
    }

    public void setStatusbarColor(int color) {
        // Ignored from Android 15 (edge to edge): the status bar view of the layout is painted as well
        getWindow().setStatusBarColor(color);
        final View statusBar = getWindow().getDecorView().getRootView().findViewById(R.id.status_bar);
        if (statusBar != null) {
            statusBar.setBackgroundColor(color);
        }
        setLightStatusbarAuto(color);
    }

    public void setStatusbarColorAuto() {
        // we don't want to use statusbar color because we are doing the color darkening on our own to support KitKat
        setStatusbarColor(ThemeStore.primaryColor(this));
    }

    public void setTaskDescriptionColor(@ColorInt int color) {
        ATH.setTaskDescriptionColor(this, color);
    }

    public void setTaskDescriptionColorAuto() {
        setTaskDescriptionColor(ThemeStore.primaryColor(this));
    }

    public void setNavigationbarColor(int color) {
        navigationBarColor = ThemeStore.coloredNavigationBar(this) ? color : Color.BLACK;
        // The window colour is ignored from Android 15: the view behind the navigation bar shows it
        ATH.setNavigationbarColor(this, navigationBarColor);
        if (navigationBarBackground != null) {
            navigationBarBackground.setBackgroundColor(navigationBarColor);
        }
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightNavigationBars(ColorUtil.isColorLight(navigationBarColor));
    }

    /** @return the colour currently shown behind the navigation bar */
    @ColorInt
    public int getNavigationbarColor() {
        return navigationBarColor;
    }

    public void setNavigationbarColorAuto() {
        setNavigationbarColor(ThemeStore.navigationBarColor(this));
    }

    public void setLightStatusbar(boolean enabled) {
        // Not the legacy flags of ATH: ignored once the appearance is set through the controller (edge to edge)
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(enabled);
    }

    public void setLightStatusbarAuto(int bgColor) {
        setLightStatusbar(ColorUtil.isColorLight(bgColor));
    }
}
