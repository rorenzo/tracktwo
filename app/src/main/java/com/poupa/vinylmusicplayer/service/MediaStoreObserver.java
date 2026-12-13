package com.poupa.vinylmusicplayer.service;

import android.database.ContentObserver;
import android.os.Handler;

public class MediaStoreObserver extends ContentObserver implements Runnable {
    // milliseconds to delay before calling refresh to aggregate events
    private static final long REFRESH_DELAY = 500;
    private final Handler mHandler;
    private final MusicService mMusicService;

    public MediaStoreObserver(MusicService musicService, Handler handler) {
        super(handler);
        mHandler = handler;
        mMusicService = musicService;
    }

    @Override
    public void onChange(boolean selfChange) {
        // if a change is detected, remove any scheduled callback
        // then post a new one. This is intended to prevent closely
        // spaced events from generating multiple refresh calls.
        // No lock on the service: Handler is thread safe, and MusicService.onCreate calls this on the main
        // thread while the queue restore may hold the service during MediaPlayer.prepare(); waiting there kept
        // the service from reaching startForeground() in time (ANR seen on the emulator, 13/12/2026)
        if (mHandler.getLooper().getThread().isAlive()) {
            mHandler.removeCallbacks(this);
            mHandler.postDelayed(this, REFRESH_DELAY);
        }
    }

    @Override
    public void run() {
        // actually call refresh when the delayed callback fires
        // do not send a sticky broadcast here
        mMusicService.handleAndSendChangeInternal(MusicService.MEDIA_STORE_CHANGED);
    }
}