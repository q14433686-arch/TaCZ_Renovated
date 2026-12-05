package com.tacz.guns.util.time;

import java.util.function.LongSupplier;

/**
 * Monotonic, pause-aware time for local gun actions and their visual effects.
 *
 * <p>This is deliberately <em>not</em> the shooting wire clock. Servers (including older
 * TaCZ versions) validate a wall-clock duration since their own synchronization point, so
 * the client must still send {@code System.currentTimeMillis() - clientBaseTimestamp}.
 * Nor may the integrated server use this client clock for its authoritative state.</p>
 *
 * <p>The millisecond value starts near the wall clock for the benefit of existing client
 * animation scripts, but is thereafter monotonic and excludes single-player pause time.
 * It is not a date and must never be persisted or compared with a different clock.</p>
 */
public final class ClientGunTime {
    private static final Clock CLOCK = new Clock(System::nanoTime, System.currentTimeMillis());

    private ClientGunTime() {
    }

    public static long nowNanos() {
        return CLOCK.nowNanos();
    }

    public static long nowMillis() {
        return CLOCK.nowMillis();
    }

    public static boolean shouldTick() {
        return !CLOCK.isPaused();
    }

    public static long epoch() {
        return CLOCK.epoch();
    }

    /** Called on the client thread after Minecraft actually changes its pause state. */
    public static void setPaused(boolean paused) {
        CLOCK.setPaused(paused);
    }

    /** Invalidate per-player work while retaining the current pause state. */
    public static void invalidateEpoch() {
        CLOCK.invalidateEpoch();
    }

    /** End a client session, unpause and invalidate work without moving time backwards. */
    public static void resetEpoch() {
        CLOCK.resetEpoch();
    }

    public static boolean isWithin(long timestamp, long durationMillis) {
        long elapsed = nowMillis() - timestamp;
        return timestamp >= 0 && elapsed >= 0 && elapsed < durationMillis;
    }
    public static boolean hasElapsed(long timestamp, long durationMillis) {
        return timestamp >= 0 && nowMillis() - timestamp >= durationMillis;
    }

    static final class Clock {
        private final LongSupplier nanos;
        private final long originNanos;
        private final long originMillis;
        private long pauseStarted;
        private long pausedNanos;
        private volatile boolean paused;
        private volatile long epoch;

        Clock(LongSupplier nanos, long originMillis) {
            this.nanos = nanos;
            this.originNanos = nanos.getAsLong();
            this.originMillis = originMillis;
        }

        private long elapsedNanos() {
            return (paused ? pauseStarted : nanos.getAsLong()) - originNanos - pausedNanos;
        }

        synchronized long nowNanos() {
            return elapsedNanos();
        }

        synchronized long nowMillis() {
            return originMillis + elapsedNanos() / 1_000_000L;
        }

        boolean isPaused() {
            return paused;
        }

        long epoch() {
            return epoch;
        }

        synchronized void setPaused(boolean value) {
            if (value == paused) {
                return;
            }
            long raw = nanos.getAsLong();
            if (value) {
                pauseStarted = raw;
            } else {
                pausedNanos += raw - pauseStarted;
            }
            paused = value;
        }

        synchronized void invalidateEpoch() {
            epoch++;
        }

        synchronized void resetEpoch() {
            setPaused(false);
            invalidateEpoch();
        }
    }
}
