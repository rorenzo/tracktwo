package com.poupa.vinylmusicplayer.service;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Detects a playback that should be running but does not reach the end of the track by itself.
 *
 * Safety net for files on which the platform player reports neither the completion nor an error.
 * Seen in Android Auto, on tracks played through the hardware (offload) path: at the end of the audio,
 * the output stops but the completion never comes. Then either the position keeps running beyond the
 * duration, or it stops progressing while the audio output is still reported as active (field test
 * of 09/12/2026: 53 s of silence after a FLAC track whose duration was exact).
 * Without it, the playback stays in silence for a long time, while the media session still says "playing".
 *
 * The position reported by the player is not trusted alone. The detector also keeps a wall clock
 * estimate of the position: the last position reached at a normal pace, plus the time elapsed since.
 * While the position progresses normally the two are the same. When it stops progressing (still,
 * jittering, slower than half the normal pace, or jumping back without a seek), the estimate keeps
 * running, and goes beyond the end of the track once its remaining time has elapsed.
 *
 * The end is detected about one second after it when nothing can be left to play: the duration of the
 * format is exact, or the audio output has stopped. Otherwise (e.g. MP3 whose duration is only an
 * estimate, while some audio is still being played), larger margins apply, and a position still for
 * a while close to the end is taken for the end. With an exact duration, a still position is not enough:
 * the time of the end is known, and no audio is cut before it.
 * A short stall in the middle of a track is left alone: the estimate gets back to the real position as
 * soon as it progresses again. A stall longer than the rest of the track is the end of the track.
 *
 * Pure logic without Android dependency, so that it can be unit tested.
 */
class PlaybackStallDetector {
    /** Why the end of the track was detected, for the logs */
    enum Reason {
        /** The position runs beyond the duration */
        POSITION_BEYOND_END,
        /** The position does not progress any more, and the time left to play it has elapsed */
        TIME_BEYOND_END,
        /** At the end of the track, with nothing left in the audio output */
        AUDIO_STOPPED_AT_END,
        /** The position has been still for a while, close to the end */
        STALLED_NEAR_END,
        /** The player lost its track (e.g. after an error) without moving on to another one */
        PLAYER_LOST_TRACK
    }

    /**
     * How far beyond the duration the playback may run before the track is considered as ended,
     * when the duration may be an estimate (e.g. VBR MP3 without header) and some audio is still being played.
     */
    static final int BEYOND_END_GRACE_MS = 10000;

    /** How far beyond an exact duration the playback may run before the track is considered as ended */
    static final int BEYOND_EXACT_END_GRACE_MS = 1000;

    /** The last part of the track, where a stopped audio output means the end of the track */
    static final int AT_END_MS = 1000;

    /** How long the audio output must stay stopped at the end of the track before the track is considered as ended */
    static final long AUDIO_STOPPED_TIMEOUT_MS = 1000L;

    /** How long the position must stay without progress before the playback is considered as stalled */
    static final long STALL_TIMEOUT_MS = 5000L;

    /** A stall closer than this to the end of the track is considered as the end of the track */
    static final int NEAR_END_MS = 15000;

    /** After reporting the end, wait that long before reporting it again if the track did not change */
    static final long REPORT_RETRY_MS = 10000L;

    /** Period of the checks during the playback */
    static final long CHECK_PERIOD_MS = 1000L;

    /** Period of the checks close to the end (and beyond), so that the end is detected about one second after it */
    static final long CHECK_PERIOD_AT_END_MS = 250L;

    /** How close to the end the checks become more frequent: one regular period before the last part of the track */
    static final int CHECK_AT_END_WINDOW_MS = AT_END_MS + (int) CHECK_PERIOD_MS;

    /**
     * Two samples closer than this in time tell nothing about the pace of the playback:
     * the second one is not used to judge the progress.
     */
    static final long MIN_SAMPLE_INTERVAL_MS = 100L;

    /**
     * File extensions of the formats whose duration is read from the file, not estimated:
     * the position cannot run beyond it while some audio is still being played.
     * Not MP3: without a VBR header, its duration is estimated from the bitrate of the first frame.
     */
    private static final Set<String> EXACT_DURATION_EXTENSIONS = new HashSet<>(Arrays.asList(
            "flac", "ogg", "oga", "opus", "m4a", "m4b", "mp4", "wav"));

    private static final long NEVER = Long.MIN_VALUE;
    private static final int NO_POSITION = Integer.MIN_VALUE;

    /** Last sample used to judge the pace of the playback */
    private int lastPosition = NO_POSITION;
    private long lastSampleAt = NEVER;

    /** Last time the position progressed at a normal pace (or the playback was (re)started) */
    private long lastProgressAt = 0L;

    /**
     * Anchor of the wall clock estimate: a position reached at a normal pace, and when.
     * It never moves back between two resets, so that a position jumping back by itself does not
     * postpone the end of the track. The resets happen on our own seeks, track changes and (re)starts.
     */
    private int anchorPosition = NO_POSITION;
    private long anchorAt = NEVER;

    private long audioStoppedSince = NEVER;
    private long reportedAt = NEVER;
    @Nullable
    private Reason lastReason = null;

    /** @return whether the format of the file at this path has an exact duration */
    static boolean isDurationExact(@Nullable final String path) {
        if (path == null) {return false;}
        final int dot = path.lastIndexOf('.');
        if ((dot < 0) || (dot < path.lastIndexOf('/'))) {return false;}
        return EXACT_DURATION_EXTENSIONS.contains(path.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    /** @return whether the position is close to the end of the track, or beyond: the checks are then more frequent */
    static boolean isCloseToTheEnd(final int position, final int duration) {
        return (duration > 0) && (position >= duration - CHECK_AT_END_WINDOW_MS);
    }

    /** @return the delay before the next check, given the current position and duration of the track */
    static long checkPeriodMs(final int position, final int duration) {
        return isCloseToTheEnd(position, duration) ? CHECK_PERIOD_AT_END_MS : CHECK_PERIOD_MS;
    }

    /** To be called when the track changes, or when the playback (re)starts or is moved (seek) */
    void reset(final long now) {
        lastPosition = NO_POSITION;
        lastSampleAt = NEVER;
        lastProgressAt = now;
        anchorPosition = NO_POSITION;
        anchorAt = NEVER;
        audioStoppedSince = NEVER;
        reportedAt = NEVER;
        lastReason = null;
    }

    /**
     * @return the position the playback should have reached by now if it had kept a normal pace since it last did,
     * or {@link Integer#MIN_VALUE} if not known yet (no position since the last reset)
     */
    int expectedPosition(final long now) {
        if (anchorAt == NEVER) {return NO_POSITION;}
        final long expected = anchorPosition + (now - anchorAt);
        return (int) Math.min(expected, Integer.MAX_VALUE);
    }

    /**
     * @return the furthest of the reported and the expected positions, to decide whether the end is close
     * (see {@link #isCloseToTheEnd(int, int)}): a position that stopped progressing must not hide the end.
     * The reported position as is if it is not available (negative).
     */
    int effectivePosition(final int position, final long now) {
        if (position < 0) {return position;}
        return Math.max(position, expectedPosition(now));
    }

    /** @return why the end was last reported, null if it was not since the last reset */
    @Nullable
    Reason getLastReason() {
        return lastReason;
    }

    /**
     * To be called periodically while the playback is supposed to be running.
     *
     * @param position          the current position of the player (negative if not available)
     * @param duration          the duration of the track (negative or zero if not available)
     * @param durationExact     whether the duration is exact (see {@link #isDurationExact(String)})
     * @param audioOutputActive whether some audio is being output (true if not known)
     * @param playerInitialized whether the player still holds the track
     * @param now               a monotonic clock, in milliseconds
     * @return true if the track should be considered as ended
     */
    boolean isStalledAtEnd(final int position, final int duration, final boolean durationExact,
                           final boolean audioOutputActive, final boolean playerInitialized, final long now) {
        final boolean progressing = sample(position, now);
        if (audioOutputActive) {
            audioStoppedSince = NEVER;
        } else if (audioStoppedSince == NEVER) {
            audioStoppedSince = now;
        }

        final Reason reason = whyOver(position, duration, durationExact, playerInitialized, progressing, now);
        if (reason == null) {return false;}

        // Do not report the same end again right away: let the caller move on to the next track
        if ((reportedAt != NEVER) && (now - reportedAt < REPORT_RETRY_MS)) {return false;}
        reportedAt = now;
        lastReason = reason;
        return true;
    }

    /**
     * Record a position sample, and judge the pace of the playback since the previous one.
     *
     * @return whether the position progresses at a normal pace (always true for the first position after a reset)
     */
    private boolean sample(final int position, final long now) {
        if (position < 0) {return false;}

        if (lastSampleAt == NEVER) {
            // First position since the reset: the reference of the pace and of the estimate
            lastPosition = position;
            lastSampleAt = now;
            lastProgressAt = now;
            anchorPosition = position;
            anchorAt = now;
            return true;
        }

        final long elapsed = now - lastSampleAt;
        if (elapsed < MIN_SAMPLE_INTERVAL_MS) {
            // Too close to the previous sample to judge the pace; keep the previous one as the reference
            return (lastProgressAt == lastSampleAt);
        }

        // At least half the normal pace. Not just a different value: a position jittering by a few ms
        // around the same point (seen with timestamps corrected by the platform) is not a progress
        final long advance = (long) position - lastPosition;
        final boolean progressing = (advance > 0) && (2 * advance >= elapsed);
        lastPosition = position;
        lastSampleAt = now;
        if (!progressing) {return false;}

        lastProgressAt = now;
        // Back on track: the estimate follows the position again, the time lost in a stall is forgiven.
        // Unless the position jumped back by itself (no seek, which would have reset the detector):
        // then the estimate keeps running until the position has caught up with it
        if (position >= anchorPosition) {
            anchorPosition = position;
            anchorAt = now;
        }
        return true;
    }

    @Nullable
    private Reason whyOver(final int position, final int duration, final boolean durationExact,
                           final boolean playerInitialized, final boolean progressing, final long now) {
        if (playerInitialized && (duration > 0) && (position >= 0)) {
            final int grace = durationExact ? BEYOND_EXACT_END_GRACE_MS : BEYOND_END_GRACE_MS;

            // Running beyond the end, playing silence
            final int beyondEnd = position - duration;
            if (beyondEnd > grace) {return Reason.POSITION_BEYOND_END;}

            // The position stopped progressing, and the time it had left to play has elapsed
            final int expected = expectedPosition(now);
            if ((expected != NO_POSITION) && ((long) expected - duration > grace)) {return Reason.TIME_BEYOND_END;}

            // At the end, with nothing left in the audio output
            final boolean audioStopped = (audioStoppedSince != NEVER) && (now - audioStoppedSince >= AUDIO_STOPPED_TIMEOUT_MS);
            if ((beyondEnd >= -AT_END_MS) && audioStopped) {return Reason.AUDIO_STOPPED_AT_END;}
        }

        if (progressing || (now - lastProgressAt < STALL_TIMEOUT_MS)) {return null;}

        // The player lost its track (e.g. after an error) without moving on to another one
        if (!playerInitialized) {return Reason.PLAYER_LOST_TRACK;}

        // Unknown duration or position: the end cannot be told apart from a stall in the middle of the track
        if ((duration <= 0) || (position < 0)) {return null;}

        // With an exact duration, the time of the end is known (TIME_BEYOND_END above): a position without progress
        // before it must not cut the audio that may still be played, e.g. by a player whose position stopped updating
        if (durationExact) {return null;}

        // Still near the end: the audio may end a bit before an estimated duration
        return (position >= duration - NEAR_END_MS) ? Reason.STALLED_NEAR_END : null;
    }

    /** @return a short description of the state, for the logs */
    @NonNull
    String describe(final long now) {
        final int expected = expectedPosition(now);
        return "expected=" + ((expected == NO_POSITION) ? "?" : String.valueOf(expected))
                + " sinceProgress=" + (now - lastProgressAt)
                + " audioStoppedFor=" + ((audioStoppedSince == NEVER) ? 0 : now - audioStoppedSince);
    }
}
