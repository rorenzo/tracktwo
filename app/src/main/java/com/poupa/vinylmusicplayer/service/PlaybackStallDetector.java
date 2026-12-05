package com.poupa.vinylmusicplayer.service;

/**
 * Detects a playback that should be running but does not progress anymore at the end of the track.
 *
 * Safety net for files on which the platform player reports neither the completion nor an error
 * (e.g. some MP3 with a malformed tail): without it, the playback stays stuck in silence forever,
 * while the media session still says "playing".
 * A stall in the middle of a track is not handled: it cannot be told apart from a legit playback hiccup.
 *
 * Pure logic without Android dependency, so that it can be unit tested.
 */
class PlaybackStallDetector {
    /** How long the position must stay still before the playback is considered as stalled */
    static final long STALL_TIMEOUT_MS = 5000L;

    /** A stall closer than this to the end of the track is considered as the end of the track */
    static final int NEAR_END_MS = 15000;

    private int lastPosition = Integer.MIN_VALUE;
    private long lastProgressAt = 0L;

    /** To be called when the track changes, or when the playback (re)starts */
    void reset(final long now) {
        lastPosition = Integer.MIN_VALUE;
        lastProgressAt = now;
    }

    /**
     * To be called periodically while the playback is supposed to be running.
     *
     * @param position          the current position of the player (negative if not available)
     * @param duration          the duration of the track (negative or zero if not available)
     * @param playerInitialized whether the player still holds the track
     * @param now               a monotonic clock, in milliseconds
     * @return true if the track should be considered as ended
     */
    boolean isStalledAtEnd(final int position, final int duration, final boolean playerInitialized, final long now) {
        if (position != lastPosition) {
            lastPosition = position;
            lastProgressAt = now;
            return false;
        }
        if (now - lastProgressAt < STALL_TIMEOUT_MS) {return false;}

        final boolean stalledAtEnd;
        if (!playerInitialized) {
            // The player lost its track (e.g. after an error) without moving on to another one
            stalledAtEnd = true;
        } else if (duration <= 0) {
            // Unknown duration: the end cannot be told apart from a stall in the middle of the track
            stalledAtEnd = false;
        } else {
            stalledAtEnd = (position >= duration - NEAR_END_MS);
        }

        if (stalledAtEnd) {
            // Do not report the same stall again right away: let the caller move on to the next track
            lastProgressAt = now;
        }
        return stalledAtEnd;
    }
}
