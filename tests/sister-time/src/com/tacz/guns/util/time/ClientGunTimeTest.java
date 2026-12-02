package com.tacz.guns.util.time;

import java.util.concurrent.atomic.AtomicLong;

/** Deterministic test of the production clock with a fake monotonic source. */
public final class ClientGunTimeTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        AtomicLong nanos = new AtomicLong(-42);
        ClientGunTime.Clock clock = new ClientGunTime.Clock(nanos::get, 1_700_000_000_000L);
        check(clock.nowNanos() == 0, "initial nanos");
        check(clock.nowMillis() == 1_700_000_000_000L, "millis start near wall clock");
        nanos.addAndGet(7_000_000L);
        clock.setPaused(true);
        nanos.addAndGet(9_000_000_000L);
        clock.setPaused(true);
        check(clock.isPaused() && clock.nowNanos() == 7_000_000L, "idempotent pause freezes nanos");
        check(clock.nowMillis() == 1_700_000_000_007L, "pause freezes millis");
        clock.setPaused(false);
        clock.setPaused(false);
        nanos.addAndGet(3_000_000L);
        check(clock.nowNanos() == 10_000_000L, "resume excludes paused duration");
        clock.setPaused(true);
        nanos.addAndGet(40_000_000_000L);
        clock.invalidateEpoch();
        check(clock.epoch() == 1 && clock.isPaused() && clock.nowNanos() == 10_000_000L,
                "player invalidation preserves pause and time");
        clock.resetEpoch();
        check(clock.epoch() == 2 && !clock.isPaused(), "session reset unpauses and advances epoch");
        check(clock.nowNanos() == 10_000_000L, "reset never rewinds or jumps");
        nanos.addAndGet(2_000_000L);
        check(clock.nowMillis() == 1_700_000_000_012L, "new session continues monotonically");

        // System.nanoTime may be negative or wrap its signed representation.
        AtomicLong wrapping = new AtomicLong(Long.MAX_VALUE - 10);
        ClientGunTime.Clock wrapClock = new ClientGunTime.Clock(wrapping::get, 10_000L);
        wrapping.addAndGet(25);
        check(wrapClock.nowNanos() == 25, "signed nanoTime wrap");
        wrapClock.setPaused(true);
        wrapping.addAndGet(99);
        wrapClock.setPaused(false);
        wrapping.addAndGet(5);
        check(wrapClock.nowNanos() == 30, "pause across signed wrap");
        System.out.println("ClientGunTime deterministic clock tests passed");
    }
}
