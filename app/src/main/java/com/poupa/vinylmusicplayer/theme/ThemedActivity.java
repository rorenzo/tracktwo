package com.poupa.vinylmusicplayer.theme;

import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

/**
 * Base of the activities that follow the colours of the user (PB-048, in place of ATHToolbarActivity):
 * - the content of the support toolbar takes colours readable on its background;
 * - an activity created before a change of the colours recreates itself when it comes back.
 */
public abstract class ThemedActivity extends AppCompatActivity {
    private long createdAt;
    @Nullable
    private Toolbar toolbar;

    @Override
    protected void onCreate(@Nullable final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        createdAt = System.currentTimeMillis();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ThemeStore.changedAt(this) > createdAt) {
            postRecreate();
        }
    }

    /** Recreates the activity after the current message: recreating inside onResume would pause one not resumed yet */
    public void postRecreate() {
        new Handler(Looper.getMainLooper()).post(this::recreate);
    }

    @Override
    public void setSupportActionBar(@Nullable final Toolbar toolbar) {
        this.toolbar = toolbar;
        super.setSupportActionBar(toolbar);
    }

    @Override
    public boolean onCreateOptionsMenu(final Menu menu) {
        ToolbarContentTintHelper.handleOnCreateOptionsMenu(this, toolbar, menu, toolbarBackgroundColor(toolbar));
        return super.onCreateOptionsMenu(menu);
    }

    /** @return the colour of the toolbar background, transparent when it is not a plain colour */
    public static int toolbarBackgroundColor(@Nullable final Toolbar toolbar) {
        return ((toolbar != null) && (toolbar.getBackground() instanceof ColorDrawable)) ? ((ColorDrawable) toolbar.getBackground()).getColor() : 0;
    }
}
