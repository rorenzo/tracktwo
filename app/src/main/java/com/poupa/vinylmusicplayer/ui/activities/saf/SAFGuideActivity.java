package com.poupa.vinylmusicplayer.ui.activities.saf;

import android.os.Build;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.ui.activities.intro.SlidesActivity;

/** How to grant the access to a folder, before the system folder picker; "Done" lets the caller open it */
public class SAFGuideActivity extends SlidesActivity {
    @Override
    protected void addSlides() {
        final String title = String.format(getString(R.string.saf_guide_slide1_title), getString(R.string.app_name));
        addSlide(new Slide(title, getText(R.string.saf_guide_slide1_description), R.drawable.saf_guide_1, R.color.md_indigo_300));
        addSlide(new Slide(getText(R.string.saf_guide_slide2_title),
                getText((Build.VERSION.SDK_INT < Build.VERSION_CODES.R) ? R.string.saf_guide_slide2_description : R.string.saf_guide_slide2_description_android_r),
                R.drawable.saf_guide_2, R.color.md_indigo_500));
        addSlide(new Slide(getText(R.string.saf_guide_slide3_title), getText(R.string.saf_guide_slide3_description),
                R.drawable.saf_guide_3, R.color.md_indigo_700));
    }
}
