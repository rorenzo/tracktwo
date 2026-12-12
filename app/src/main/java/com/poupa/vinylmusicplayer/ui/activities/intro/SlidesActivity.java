package com.poupa.vinylmusicplayer.ui.activities.intro;

import android.animation.ArgbEvaluator;
import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.activity.EdgeToEdge;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.views.PageDots;

import java.util.ArrayList;
import java.util.List;

/**
 * Pages to swipe, each with an image, a title and a text on its own colour (the introduction and the guide to the
 * folder access), in place of the abandoned material-intro (PB-048). The colours blend while swiping; the button
 * says "Next" and, on the last page, "Done", which closes with RESULT_OK; Back closes with RESULT_CANCELED.
 */
public abstract class SlidesActivity extends AppCompatActivity {
    /** One page: texts, image and background colour */
    protected static final class Slide {
        final CharSequence title;
        final CharSequence description;
        @DrawableRes final int image;
        @ColorRes final int background;

        public Slide(@NonNull final CharSequence title, @NonNull final CharSequence description, @DrawableRes final int image,
                     @ColorRes final int background) {
            this.title = title;
            this.description = description;
            this.image = image;
            this.background = background;
        }
    }

    private final List<Slide> slides = new ArrayList<>();
    private final ArgbEvaluator blend = new ArgbEvaluator();
    private ViewPager2 pager;
    private PageDots dots;
    private MaterialButton next;
    private View root;

    protected final void addSlide(@NonNull final Slide slide) {
        slides.add(slide);
    }

    /** Subclasses add their slides here, before the pages are built */
    protected abstract void addSlides();

    @Override
    protected void onCreate(@Nullable final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_slides);
        root = findViewById(R.id.slides_root);
        drawUnderSystemBars();
        pager = findViewById(R.id.slides_pager);
        dots = findViewById(R.id.slides_dots);
        next = findViewById(R.id.slides_next);

        addSlides();
        pager.setAdapter(new SlideAdapter());
        dots.setCount(slides.size());
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageScrolled(final int position, final float offset, final int offsetPixels) {
                final int from = colorOf(position);
                final int to = colorOf(Math.min(position + 1, slides.size() - 1));
                applyColor((int) blend.evaluate(offset, from, to));
                dots.setPosition(position + offset);
            }

            @Override
            public void onPageSelected(final int position) {
                next.setText((position == slides.size() - 1) ? R.string.intro_done : R.string.intro_next);
            }
        });
        next.setOnClickListener(v -> {
            final int current = pager.getCurrentItem();
            if (current < slides.size() - 1) {
                pager.setCurrentItem(current + 1);
            } else {
                setResult(Activity.RESULT_OK);
                finish();
            }
        });
        applyColor(colorOf(0));
    }

    /**
     * Edge to edge on every version (mandatory from Android 15, PB-014): the colour of the page goes under the
     * system bars, and the content keeps clear of them and of the cutouts
     */
    private void drawUnderSystemBars() {
        EdgeToEdge.enable(this);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            final Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private int colorOf(final int position) {
        return ContextCompat.getColor(this, slides.get(position).background);
    }

    /** Background and readable text on it: dark text on light colours, white on dark ones */
    private void applyColor(final int background) {
        root.setBackgroundColor(background);
        final boolean light = isLight(background);
        final WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(getWindow(), root);
        bars.setAppearanceLightStatusBars(light);
        bars.setAppearanceLightNavigationBars(light);
        final int text = light ? 0xDE000000 : Color.WHITE;
        next.setTextColor(text);
        dots.setColor(text);
    }

    static boolean isLight(final int color) {
        return ColorUtils.calculateLuminance(color) > 0.5;
    }

    private final class SlideAdapter extends RecyclerView.Adapter<SlideAdapter.Holder> {
        final class Holder extends RecyclerView.ViewHolder {
            final ImageView image;
            final TextView title;
            final TextView description;

            Holder(@NonNull final View view) {
                super(view);
                image = view.findViewById(R.id.slide_image);
                title = view.findViewById(R.id.slide_title);
                description = view.findViewById(R.id.slide_description);
            }
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull final ViewGroup parent, final int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.fragment_simple_slide_large_image, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull final Holder holder, final int position) {
            final Slide slide = slides.get(position);
            holder.image.setImageResource(slide.image);
            holder.title.setText(slide.title);
            holder.description.setText(slide.description);
            final int text = isLight(colorOf(position)) ? 0xDE000000 : Color.WHITE;
            holder.title.setTextColor(text);
            holder.description.setTextColor(ColorUtils.setAlphaComponent(text, 0xB3));
        }

        @Override
        public int getItemCount() {
            return slides.size();
        }
    }
}
