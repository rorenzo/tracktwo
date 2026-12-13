package com.poupa.vinylmusicplayer.dialogs;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.Dialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.ColorUtils;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.slider.Slider;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.databinding.DialogSleepTimerBinding;
import com.poupa.vinylmusicplayer.dialogs.base.Dialogs;
import com.poupa.vinylmusicplayer.helper.MusicPlayerRemote;
import com.poupa.vinylmusicplayer.helper.PendingIntentCompat;
import com.poupa.vinylmusicplayer.service.MusicService;
import com.poupa.vinylmusicplayer.theme.ThemeStore;
import com.poupa.vinylmusicplayer.util.MusicUtil;
import com.poupa.vinylmusicplayer.util.PreferenceUtil;
import com.poupa.vinylmusicplayer.util.SafeToast;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
public class SleepTimerDialog extends DialogFragment {
    /**
     * Request code of the timer's PendingIntent. Not 0: the notification's delete intent is ACTION_QUIT to the same
     * service with code 0, so the timer "found" it whenever the notification was up (Cancel shown with no timer)
     */
    private static final int TIMER_REQUEST_CODE = 1;
    /** The two kinds of timer, with and without "finish last song" */
    private static final String[] TIMER_ACTIONS = {MusicService.ACTION_QUIT, MusicService.ACTION_PENDING_QUIT};

    /** Minutes, 0 to 120; the text field may ask for more (PB-048: Material slider in place of SeekArc) */
    Slider seekArc;
    private EditText timerDisplay;
    private CheckBox shouldFinishLastSong;

    int seekArcProgress;
    AlertDialog materialDialog;
    private TimerUpdater timerUpdater;
    final AtomicBoolean changingText = new AtomicBoolean(false);

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        timerUpdater.cancel();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        Activity activity = requireActivity();
        DialogSleepTimerBinding binding = DialogSleepTimerBinding.inflate(getLayoutInflater());
        seekArc = binding.seekArc;
        timerDisplay = binding.timerDisplay;
        shouldFinishLastSong = binding.shouldFinishLastSong;

        timerUpdater = new TimerUpdater();
        // The neutral button cancels a running timer; its text is set (and the button shown) by updateCancelButton
        materialDialog = Dialogs.builder(activity)
                .setTitle(activity.getResources().getString(R.string.action_sleep_timer))
                .setView(binding.getRoot())
                .setPositiveButton(R.string.action_set, (dialog, which) -> {
                    PreferenceUtil.getInstance().setSleepTimerFinishMusic(shouldFinishLastSong.isChecked());

                    final int minutes = seekArcProgress;

                    cancelTimer(activity); // a timer of the other kind would keep running otherwise
                    PendingIntent pi = makeTimerPendingIntent(PendingIntent.FLAG_CANCEL_CURRENT);

                    final long nextSleepTimerElapsedTime = SystemClock.elapsedRealtime() + minutes * 60 * 1000;
                    PreferenceUtil.getInstance().setNextSleepTimerElapsedRealtime(nextSleepTimerElapsedTime);
                    AlarmManager am = (AlarmManager) activity.getSystemService(Context.ALARM_SERVICE);
                    am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, nextSleepTimerElapsedTime, pi);

                    SafeToast.show(activity, activity.getResources().getString(R.string.sleep_timer_set, minutes));
                })
                .setNeutralButton(R.string.cancel_current_timer, (dialog, which) -> {
                    if (cancelTimer(activity)) {
                        SafeToast.show(activity, activity.getResources().getString(R.string.sleep_timer_canceled));
                    }

                    MusicService musicService = MusicPlayerRemote.musicService;
                    if (musicService != null && musicService.pendingQuit) {
                        musicService.pendingQuit = false;
                        SafeToast.show(activity, activity.getResources().getString(R.string.sleep_timer_canceled));
                    }
                })
                .create();
        Dialogs.accent(materialDialog, dialog -> {
            updateCancelButton();
            if (isTimerSet()) {
                timerUpdater.start();
            }
        });

        boolean finishMusic = PreferenceUtil.getInstance().getSleepTimerFinishMusic();
        shouldFinishLastSong.setChecked(finishMusic);

        final ColorStateList positive = ColorStateList.valueOf(ThemeStore.accentColor(activity));
        seekArc.setTrackActiveTintList(positive);
        seekArc.setThumbTintList(positive);
        seekArc.setTrackInactiveTintList(ColorStateList.valueOf(ColorUtils.setAlphaComponent(positive.getDefaultColor(), 0x40)));

        seekArcProgress = PreferenceUtil.getInstance().getLastSleepTimerValue();
        updateTimeDisplayTime();
        setSlider(seekArcProgress);

        timerDisplay.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                if (changingText.get()) {
                    return;
                }
                changingText.set(true);
                String val = s.toString();
                if (val.isEmpty()) {
                    val = "0";
                }
                seekArcProgress = Integer.parseInt(val);
                setSlider(seekArcProgress);
                PreferenceUtil.getInstance().setLastSleepTimerValue(seekArcProgress);
                changingText.set(false);
            }
        });

        seekArc.addOnChangeListener((slider, value, fromUser) -> {
            if (!fromUser) {return;}
            seekArcProgress = (int) value;
            if (!changingText.get()) {
                updateTimeDisplayTime();
            }
        });
        seekArc.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull Slider slider) {}

            @Override
            public void onStopTrackingTouch(@NonNull Slider slider) {
                PreferenceUtil.getInstance().setLastSleepTimerValue(seekArcProgress);
            }
        });

        return materialDialog;
    }

    /** The slider stops at 120 minutes and refuses values outside its range; the text field may ask for more */
    private void setSlider(final int minutes) {
        seekArc.setValue(Math.max(seekArc.getValueFrom(), Math.min(seekArc.getValueTo(), minutes)));
    }

    void updateTimeDisplayTime() {
        timerDisplay.setText(String.valueOf(seekArcProgress));
    }

    /** The timer of the kind chosen in the dialog now */
    private PendingIntent makeTimerPendingIntent(int flag) {
        return makeTimerPendingIntent(shouldFinishLastSong.isChecked() ? MusicService.ACTION_PENDING_QUIT : MusicService.ACTION_QUIT, flag);
    }

    private PendingIntent makeTimerPendingIntent(@NonNull final String action, int flag) {
        return PendingIntentCompat.getService(getActivity(), TIMER_REQUEST_CODE,
                new Intent(getActivity(), MusicService.class).setAction(action), flag);
    }

    /**
     * Looks for the timer of either kind: "finish last song" may have been toggled since the timer was set, and an
     * alarm is found only with the action it was set with (Vinyl looked with the box as it is now, and missed it)
     */
    private boolean isTimerSet() {
        // A PendingIntent may outlive the alarm that fired it: the time set tells whether it is still to come
        if (PreferenceUtil.getInstance().getNextSleepTimerElapsedRealTime() <= SystemClock.elapsedRealtime()) {return false;}
        for (final String action : TIMER_ACTIONS) {
            if (makeTimerPendingIntent(action, PendingIntent.FLAG_NO_CREATE) != null) {return true;}
        }
        return false;
    }

    /** Cancels the timer, of either kind (see isTimerSet); @return whether there was one */
    private boolean cancelTimer(@NonNull final Context context) {
        final AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        boolean canceled = false;
        for (final String action : TIMER_ACTIONS) {
            final PendingIntent previous = makeTimerPendingIntent(action, PendingIntent.FLAG_NO_CREATE);
            if (previous != null) {
                am.cancel(previous);
                previous.cancel();
                canceled = true;
            }
        }
        return canceled;
    }

    void updateCancelButton() {
        final Button cancel = materialDialog.getButton(DialogInterface.BUTTON_NEUTRAL);
        if (cancel == null) {return;}
        MusicService musicService = MusicPlayerRemote.musicService;
        final boolean timerSet = isTimerSet();
        if ((musicService != null && musicService.pendingQuit) || timerSet) {
            cancel.setVisibility(View.VISIBLE);
            cancel.setText(R.string.cancel_current_timer);
        } else {
            cancel.setVisibility(View.GONE);
        }
    }

    private class TimerUpdater extends CountDownTimer {
        TimerUpdater() {
            super(PreferenceUtil.getInstance().getNextSleepTimerElapsedRealTime() - SystemClock.elapsedRealtime(), 1000);
        }

        @Override
        public void onTick(long millisUntilFinished) {
            final Button cancel = materialDialog.getButton(DialogInterface.BUTTON_NEUTRAL);
            if (cancel != null) {
                cancel.setVisibility(View.VISIBLE);
                cancel.setText(materialDialog.getContext().getString(R.string.cancel_current_timer) + " (" + MusicUtil.getReadableDurationString(millisUntilFinished) + ")");
            }
        }

        @Override
        public void onFinish() {
            updateCancelButton();
        }
    }
}
