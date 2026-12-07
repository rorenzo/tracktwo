package com.poupa.vinylmusicplayer.service;

/**
 * Detects a playback that should be running but does not reach the end of the track by itself.
 *
 * Safety net for files on which the platform player reports neither the completion nor an error
 * (e.g. some MP3 with a malformed tail). Two cases have been seen:
 * <ul>
 *     <li>the position stays still at the end of the track (stall);</li>
 *     <li>the position keeps running beyond the duration, playing silence: with the software MP3 decoder
 *     (used e.g. when the audio goes to Android Auto) the data after the audio is decoded as silence,
 *     whereas the hardware (offload) decoder used on the phone speaker ends the track normally.</li>
 * </ul>
 * Without it, the playback stays in silence for a long time, while the media session still says "playing".
 * A stall in the middle of a track is not handled: it cannot be told apart from a legit playback hiccup.
 *
 * Pure logic without Android dependency, so that it can be unit tested.
 */
class PlaybackStallDetector {
    /** How long the position must stay still before the playback is considered as stalled */
    static final long STALL_TIMEOUT_MS = 5000L;

    /** A stall closer than this to the end of the track is considered as the end of the track */
    static final int NEAR_END_MS = 15000;

    /**
     * How far beyond the duration the position may run before the track is considered as ended.
     * Not too small: for some files (VBR without header) the duration is only an estimate.
     */
    static final int BEYOND_END_GRACE_MS = 10000;

    /** After reporting the end, wait that long before reporting it again if the track did not change */
    static final long REPORT_RETRY_MS = 10000L;

    private int lastPosition = Integer.MIN_VALUE;
    private long lastProgressAt = 0L;
    private long reportedAt = Long.MIN_VALUE;

    /** To be called when the track changes, or when the playback (re)starts */
    void reset(final long now) {
        lastPosition = Integer.MIN_VALUE;
        lastProgressAt = now;
        reportedAt = Long.MIN_VALUE;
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
        final boolean progressing = (position != lastPosition);
        if (progressing) {
            lastPosition = position;
            lastProgressAt = now;
        }

        final boolean ended;
        if (playerInitialized && (duration > 0) && (position > duration + BEYOND_END_GRACE_MS)) {
            // Running beyond the end, playing silence
            ended = true;
        } else if (progressing || (now - lastProgressAt < STALL_TIMEOUT_MS)) {
            ended = false;
        } else if (!playerInitialized) {
            // The player lost its track (e.g. after an error) without moving on to another one
            ended = true;
        } else if (duration <= 0) {
            // Unknown duration: the end cannot be told apart from a stall in the middle of the track
            ended = false;
        } else {
            ended = (position >= duration - NEAR_END_MS);
        }

        if (!ended) {return false;}

        // Do not report the same end again right away: let the caller move on to the next track
        if ((reportedAt != Long.MIN_VALUE) && (now - reportedAt < REPORT_RETRY_MS)) {return false;}
        reportedAt = now;
        return true;
    }
}
