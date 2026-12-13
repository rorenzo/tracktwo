package com.poupa.vinylmusicplayer.helper;

import android.os.Handler;
import android.os.Message;

import androidx.annotation.NonNull;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
public class MusicProgressViewUpdateHelper extends Handler {
    private static final int CMD_REFRESH_PROGRESS_VIEWS = 1;

    private static final int MIN_INTERVAL = 20;
    private static final int UPDATE_INTERVAL_PLAYING = 1000;
    private static final int UPDATE_INTERVAL_PAUSED = 500;

    private final Callback callback;
    private final int intervalPlaying;
    private final int intervalPaused;
    /** Last values given to the callback; -1 after start(), so the first refresh always reaches the views */
    private int lastProgressMillis = -1;
    private int lastTotalMillis = -1;

    public void start() {
        refreshNow();
    }

    /** Gives the current values to the callback at once, even unchanged: for views whose content just changed */
    public void refreshNow() {
        lastProgressMillis = -1;
        lastTotalMillis = -1;
        queueNextRefresh(1);
    }

    public void stop() {
        removeMessages(CMD_REFRESH_PROGRESS_VIEWS);
    }

    public MusicProgressViewUpdateHelper(Callback callback) {
        this.callback = callback;
        this.intervalPlaying = UPDATE_INTERVAL_PLAYING;
        this.intervalPaused = UPDATE_INTERVAL_PAUSED;
    }

    public MusicProgressViewUpdateHelper(Callback callback, int intervalPlaying, int intervalPaused) {
        this.callback = callback;
        this.intervalPlaying = intervalPlaying;
        this.intervalPaused = intervalPaused;
    }

    @Override
    public void handleMessage(@NonNull Message msg) {
        super.handleMessage(msg);
        if (msg.what == CMD_REFRESH_PROGRESS_VIEWS) {
            queueNextRefresh(refreshProgressViews());
        }
    }

    private int refreshProgressViews() {
        final int progressMillis = MusicPlayerRemote.getSongProgressMillis();
        final int totalMillis = MusicPlayerRemote.getSongDurationMillis();

        // While paused the values rarely change, but the views redrew at every refresh (a progress indicator
        // redraws even for the same value): the screen never went idle and drew a few frames a second for
        // nothing. A seek or a new song changes the values, so it still reaches the views.
        if (progressMillis != lastProgressMillis || totalMillis != lastTotalMillis) {
            lastProgressMillis = progressMillis;
            lastTotalMillis = totalMillis;
            callback.onUpdateProgressViews(progressMillis, totalMillis);
        }

        if (!MusicPlayerRemote.isPlaying()) {
            return intervalPaused;
        }

        final int remainingMillis = intervalPlaying - progressMillis % intervalPlaying;

        return Math.max(MIN_INTERVAL, remainingMillis);
    }

    private void queueNextRefresh(final long delay) {
        final Message message = obtainMessage(CMD_REFRESH_PROGRESS_VIEWS);
        removeMessages(CMD_REFRESH_PROGRESS_VIEWS);
        sendMessageDelayed(message, delay);
    }

    public interface Callback {
        void onUpdateProgressViews(int progress, int total);
    }
}
