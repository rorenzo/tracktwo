package com.poupa.vinylmusicplayer.service;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

@RunWith(JUnit4.class)
public class PlaybackStallDetectorTest {
    private static final int DURATION_MS = 4 * 60 * 1000;
    private static final long TICK_MS = 1000L;

    /** Feed the detector once per tick with a frozen position, return the first tick count at which it reports the end */
    private static int ticksUntilEnd(final PlaybackStallDetector detector, final int position, final int duration,
                                     final boolean initialized, final int maxTicks) {
        long now = 0L;
        detector.reset(now);
        for (int tick = 1; tick <= maxTicks; ++tick) {
            now += TICK_MS;
            if (detector.isStalledAtEnd(position, duration, initialized, now)) {return tick;}
        }
        return -1;
    }

    @Test
    public void progressingPlaybackIsNeverReportedAsEnded() {
        final PlaybackStallDetector detector = new PlaybackStallDetector();
        long now = 0L;
        detector.reset(now);
        for (int position = 0; position <= DURATION_MS; position += 1000) {
            now += TICK_MS;
            assertFalse(detector.isStalledAtEnd(position, DURATION_MS, true, now));
        }
    }

    @Test
    public void playerStuckAtTheEndIsReportedAsEnded() {
        // E.g. a MP3 with a malformed tail: neither completion nor error, the position stays near the end
        final int ticks = ticksUntilEnd(new PlaybackStallDetector(), DURATION_MS - 2000, DURATION_MS, true, 30);
        assertTrue("reported after " + ticks + " ticks", ticks > 0);
        assertTrue("not before the stall timeout", ticks * TICK_MS >= PlaybackStallDetector.STALL_TIMEOUT_MS);
    }

    @Test
    public void playerStuckBeyondTheDurationIsReportedAsEnded() {
        assertTrue(ticksUntilEnd(new PlaybackStallDetector(), DURATION_MS + 500, DURATION_MS, true, 30) > 0);
    }

    @Test
    public void playerThatLostItsTrackIsReportedAsEnded() {
        // After a playback error that did not lead to another track
        assertTrue(ticksUntilEnd(new PlaybackStallDetector(), -1, -1, false, 30) > 0);
    }

    @Test
    public void stallInTheMiddleOfATrackIsNotReported() {
        assertTrue(ticksUntilEnd(new PlaybackStallDetector(), DURATION_MS / 2, DURATION_MS, true, 60) < 0);
    }

    @Test
    public void stallWithUnknownDurationIsNotReported() {
        assertTrue(ticksUntilEnd(new PlaybackStallDetector(), 30000, -1, true, 60) < 0);
    }

    @Test
    public void shortGlitchIsNotReported() {
        final PlaybackStallDetector detector = new PlaybackStallDetector();
        final int nearEnd = DURATION_MS - 1000;
        long now = 0L;
        detector.reset(now);
        // Stuck for less than the timeout, then progressing again
        for (int tick = 0; tick < 3; ++tick) {
            now += TICK_MS;
            assertFalse(detector.isStalledAtEnd(nearEnd, DURATION_MS, true, now));
        }
        now += TICK_MS;
        assertFalse(detector.isStalledAtEnd(nearEnd + 1000, DURATION_MS, true, now));
    }

    @Test
    public void sameStallIsNotReportedAgainRightAway() {
        final PlaybackStallDetector detector = new PlaybackStallDetector();
        final int nearEnd = DURATION_MS - 1000;
        long now = 0L;
        detector.reset(now);
        boolean reported = false;
        while (!reported) {
            now += TICK_MS;
            reported = detector.isStalledAtEnd(nearEnd, DURATION_MS, true, now);
        }
        // The caller is moving to the next track: no new report before another full timeout
        now += TICK_MS;
        assertFalse(detector.isStalledAtEnd(nearEnd, DURATION_MS, true, now));
    }

    @Test
    public void resetRestartsTheTimeout() {
        final PlaybackStallDetector detector = new PlaybackStallDetector();
        final int nearEnd = DURATION_MS - 1000;
        detector.reset(0L);
        assertFalse(detector.isStalledAtEnd(nearEnd, DURATION_MS, true, 1000L));
        // New track (or playback restarted) just before the timeout
        detector.reset(PlaybackStallDetector.STALL_TIMEOUT_MS);
        assertFalse(detector.isStalledAtEnd(nearEnd, DURATION_MS, true, PlaybackStallDetector.STALL_TIMEOUT_MS + 1000L));
    }
}
