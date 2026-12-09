package com.poupa.vinylmusicplayer.service.notification;

import android.app.Notification;

import androidx.core.app.NotificationCompat;

import com.poupa.vinylmusicplayer.R;

public abstract class PlayingNotification extends AbsNotification {
    private static final int NOTIFICATION_ID = 1;
    public static final String NOTIFICATION_CHANNEL_ID = "playing_notification";

    boolean stopped;

    public abstract void update();

    public synchronized void stop() {
        stopped = true;
        notificationManager.cancel(NOTIFICATION_ID);
    }

    /**
     * Puts the service in the foreground right away with a minimal notification, that {@link #update()} replaces
     * (same identifier) once the cover art is loaded. Needed before requesting the audio focus from the background
     * from Android 15 (PB-012).
     */
    public synchronized void showPlaceholder() {
        stopped = false;
        final Notification notification = new NotificationCompat.Builder(service, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(service.getCurrentSong().getTitle())
                .setOngoing(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build();
        updateImpl(notification);
    }

    void updateImpl(Notification notification) {
        service.startForeground(NOTIFICATION_ID, notification);
    }
}
