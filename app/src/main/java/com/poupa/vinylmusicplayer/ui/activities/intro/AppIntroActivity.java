package com.poupa.vinylmusicplayer.ui.activities.intro;

import com.poupa.vinylmusicplayer.R;

/**
 * Introduction shown at the first start.
 *
 * @author Karim Abou Zeid (kabouzeid)
 */
public class AppIntroActivity extends SlidesActivity {
    @Override
    protected void addSlides() {
        addSlide(new Slide(getText(R.string.app_name), getText(R.string.welcome_to_vinyl_music_player),
                R.drawable.icon_web, R.color.md_blue_grey_100));
        addSlide(new Slide(getText(R.string.label_playing_queue), getText(R.string.open_playing_queue_instruction),
                R.drawable.tutorial_queue_swipe_up, R.color.md_deep_purple_500));
        addSlide(new Slide(getText(R.string.label_playing_queue), getText(R.string.rearrange_playing_queue_instruction),
                R.drawable.tutorial_rearrange_queue, R.color.md_indigo_500));
    }
}
