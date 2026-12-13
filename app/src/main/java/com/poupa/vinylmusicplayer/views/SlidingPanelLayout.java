package com.poupa.vinylmusicplayer.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.ColorInt;
import androidx.annotation.FloatRange;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.coordinatorlayout.widget.CoordinatorLayout;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.poupa.vinylmusicplayer.R;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A panel that slides up from the bottom over a content: the player over the library, the queue over the player
 * (SPEC-UI-02, PB-048). Built on BottomSheetBehavior of Material Components in place of the abandoned
 * AndroidSlidingUpPanel, with the part of its interface TrackTwo uses, so that the callers only changed the type.
 *
 * Children, in order: the content, then the panel. A cover view is added between them.
 */
public class SlidingPanelLayout extends CoordinatorLayout {
    public enum PanelState {EXPANDED, COLLAPSED, ANCHORED, HIDDEN, DRAGGING}

    public interface PanelSlideListener {
        void onPanelSlide(View panel, @FloatRange(from = 0, to = 1) float slideOffset);

        void onPanelStateChanged(View panel, PanelState previousState, PanelState newState);
    }

    private final List<PanelSlideListener> listeners = new CopyOnWriteArrayList<>();
    private final boolean overlay;
    @ColorInt private final int fadeColor;
    private final int shadowHeight;
    private int panelHeight;
    private View content;
    private View panel;
    private View cover;
    private BottomSheetBehavior<View> behavior;
    private PanelState state = PanelState.COLLAPSED;
    private boolean touchEnabled = true;
    @Nullable private View antiDragView;
    private final Rect hitRect = new Rect();
    private final int[] location = new int[2];

    public SlidingPanelLayout(@NonNull final Context context, @Nullable final AttributeSet attrs) {
        super(context, attrs);
        final TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.SlidingPanelLayout);
        try {
            panelHeight = a.getDimensionPixelSize(R.styleable.SlidingPanelLayout_slidingPanelHeight, 0);
            shadowHeight = a.getDimensionPixelSize(R.styleable.SlidingPanelLayout_slidingShadowHeight, 0);
            overlay = a.getBoolean(R.styleable.SlidingPanelLayout_slidingOverlay, false);
            fadeColor = a.getColor(R.styleable.SlidingPanelLayout_slidingFadeColor, 0x99000000);
        } finally {
            a.recycle();
        }
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        if (getChildCount() != 2) {throw new IllegalStateException("SlidingPanelLayout needs a content and a panel");}
        content = getChildAt(0);
        panel = getChildAt(1);

        // Covers the content while the panel is open; a tap on it closes the panel
        cover = new View(getContext());
        cover.setBackgroundColor(fadeColor);
        cover.setAlpha(0f);
        cover.setVisibility(GONE);
        cover.setOnClickListener(v -> setPanelState(PanelState.COLLAPSED));
        addView(cover, 1, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        behavior = new PanelBehavior();
        behavior.setHideable(false);
        behavior.setSkipCollapsed(false);
        behavior.setFitToContents(true);
        behavior.setPeekHeight(panelHeight);
        // The activity already keeps the content clear of the navigation bar (PB-014): no inset added here
        behavior.setGestureInsetBottomIgnored(true);
        behavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull final View sheet, final int newState) {
                final PanelState previous = state;
                state = toPanelState(newState);
                if (state != previous) {
                    for (final PanelSlideListener listener : listeners) {listener.onPanelStateChanged(panel, previous, state);}
                }
                if (state == PanelState.COLLAPSED) {applyCover(0f);}
            }

            @Override
            public void onSlide(@NonNull final View sheet, final float slideOffset) {
                // Between collapsed and expanded only: negative values would mean hiding, which never happens
                final float offset = Math.max(0f, Math.min(1f, slideOffset));
                applyCover(offset);
                for (final PanelSlideListener listener : listeners) {listener.onPanelSlide(panel, offset);}
            }
        });
        final LayoutParams panelParams = (LayoutParams) panel.getLayoutParams();
        panelParams.setBehavior(behavior);
        panel.setLayoutParams(panelParams);
        panel.setElevation(shadowHeight);
        updateContentMargin();
    }

    @NonNull
    static PanelState toPanelState(final int sheetState) {
        switch (sheetState) {
            case BottomSheetBehavior.STATE_EXPANDED:
                return PanelState.EXPANDED;
            case BottomSheetBehavior.STATE_HIDDEN:
                return PanelState.HIDDEN;
            case BottomSheetBehavior.STATE_DRAGGING:
            case BottomSheetBehavior.STATE_SETTLING:
                return PanelState.DRAGGING;
            case BottomSheetBehavior.STATE_COLLAPSED:
            case BottomSheetBehavior.STATE_HALF_EXPANDED:
            default:
                return PanelState.COLLAPSED;
        }
    }

    private void applyCover(final float offset) {
        cover.setAlpha(offset);
        cover.setVisibility(offset > 0f ? VISIBLE : GONE);
    }

    /**
     * BottomSheetBehavior restores an open sheet (rotation, recreated activity) without calling onSlide: the cover
     * would stay hidden over an open panel, and a tap on the uncovered content could not close it
     */
    private void syncCoverWithState() {
        if (behavior == null) {return;}
        final int sheetState = behavior.getState();
        if ((sheetState == BottomSheetBehavior.STATE_EXPANDED) && (cover.getVisibility() != VISIBLE)) {
            applyCover(1f);
        } else if ((sheetState == BottomSheetBehavior.STATE_COLLAPSED) && (cover.getVisibility() != GONE)) {
            applyCover(0f);
        }
    }

    /**
     * After a layout BottomSheetBehavior puts the sheet at its offset plus the sheet's top margin (the parent lays
     * the child out first, then the behavior moves it by the offset), while drags and settles put it at the offset
     * alone. The queue panel of the card player has the status bar as top margin: without this correction it showed
     * that much less when closed, lost its bottom when open, and jumped by the margin at every layout.
     */
    private final class PanelBehavior extends BottomSheetBehavior<View> {
        @Override
        public boolean onLayoutChild(@NonNull final CoordinatorLayout parent, @NonNull final View child, final int layoutDirection) {
            final boolean handled = super.onLayoutChild(parent, child, layoutDirection);
            final int sheetState = getState();
            if ((sheetState != STATE_DRAGGING) && (sheetState != STATE_SETTLING)) {
                final int topMargin = ((MarginLayoutParams) child.getLayoutParams()).topMargin;
                if (topMargin != 0) {child.offsetTopAndBottom(-topMargin);}
            }
            // Not during the layout pass: changing the cover visibility requests another layout
            post(SlidingPanelLayout.this::syncCoverWithState);
            return handled;
        }
    }

    /** Without overlay, the content ends where the closed panel begins */
    private void updateContentMargin() {
        if (overlay || (content == null)) {return;}
        final LayoutParams params = (LayoutParams) content.getLayoutParams();
        if (params.bottomMargin != panelHeight) {
            params.bottomMargin = panelHeight;
            content.setLayoutParams(params);
        }
    }

    public void setPanelState(@NonNull final PanelState newState) {
        if (behavior == null) {return;}
        switch (newState) {
            case EXPANDED:
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                break;
            case HIDDEN:
                behavior.setHideable(true);
                behavior.setState(BottomSheetBehavior.STATE_HIDDEN);
                break;
            case COLLAPSED:
            case ANCHORED:
            case DRAGGING:
            default:
                behavior.setHideable(false);
                behavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
                break;
        }
    }

    /**
     * Read from the sheet itself: after a rotation BottomSheetBehavior restores its state without calling its
     * callbacks, so a cached value could say "collapsed" for an open panel
     */
    @NonNull
    public PanelState getPanelState() {
        return (behavior == null) ? state : toPanelState(behavior.getState());
    }

    public void setPanelHeight(final int height) {
        panelHeight = height;
        if (behavior != null) {behavior.setPeekHeight(height);}
        updateContentMargin();
    }

    public int getPanelHeight() {
        return panelHeight;
    }

    public void addPanelSlideListener(@NonNull final PanelSlideListener listener) {
        listeners.add(listener);
    }

    public void removePanelSlideListener(@NonNull final PanelSlideListener listener) {
        listeners.remove(listener);
    }

    public void setTouchEnabled(final boolean enabled) {
        touchEnabled = enabled;
        if (behavior != null) {behavior.setDraggable(enabled);}
    }

    /** A touch that starts on this view does not drag the panel (a list or a pager inside it scrolls instead) */
    public void setAntiDragView(@Nullable final View view) {
        antiDragView = view;
    }

    @ColorInt
    public int getCoveredFadeColor() {
        return fadeColor;
    }

    @Override
    public boolean onInterceptTouchEvent(final MotionEvent ev) {
        if ((behavior != null) && (ev.getActionMasked() == MotionEvent.ACTION_DOWN)) {
            behavior.setDraggable(touchEnabled && !isOnAntiDragView(ev));
        }
        return super.onInterceptTouchEvent(ev);
    }

    private boolean isOnAntiDragView(@NonNull final MotionEvent ev) {
        if ((antiDragView == null) || !antiDragView.isShown()) {return false;}
        antiDragView.getLocationOnScreen(location);
        hitRect.set(location[0], location[1], location[0] + antiDragView.getWidth(), location[1] + antiDragView.getHeight());
        return hitRect.contains((int) ev.getRawX(), (int) ev.getRawY());
    }
}
