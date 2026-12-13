package com.poupa.vinylmusicplayer.service.playback;

// SPEC-VIT-01: remote sources use the common queue and remain separate from local-file operations.

import androidx.annotation.Nullable;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
public interface Playback {

    boolean setDataSource(String path);

    void setNextDataSource(@Nullable String path);

    void setCallbacks(PlaybackCallbacks callbacks);

    boolean isInitialized();
    default boolean isPreparing() {return false;}

    void start();

    void stop();

    void release();

    void pause();

    boolean isPlaying();

    int duration();

    int position();

    void seek(int whereto);

    boolean setAudioSessionId(int sessionId);

    int getAudioSessionId();

    void setReplayGain(float replaygain);

    void setDuckingFactor(float duckingFactor);

    interface PlaybackCallbacks {
        default void onPlaybackPrepared() {}
        void onTrackWentToNext();

        void onTrackEnded();

        /**
         * The playback stopped by itself, without moving to another track (e.g. playback error while paused).
         * The track has to be reopened before being played again.
         */
        void onPlaybackHalted();
    }
}
