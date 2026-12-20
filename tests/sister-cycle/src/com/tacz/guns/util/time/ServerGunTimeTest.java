package com.tacz.guns.util.time;

import java.util.concurrent.atomic.AtomicLong;

/** Production GunTime.Clock with an injected monotonic source; no client event hooks. */
public final class ServerGunTimeTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        AtomicLong nanos = new AtomicLong(5_000_000_000L);
        GunTime.Clock clock = new GunTime.Clock(nanos::get);
        long start = clock.now();
        nanos.addAndGet(30_000_000L);
        check(clock.now() == start + 30_000_000L, "running time advances");
        clock.pause(true);
        long frozen = clock.now();
        nanos.addAndGet(2_000_000_000L);
        check(clock.now() == frozen, "pause freezes gameplay clock");
        long epoch = clock.generation();
        clock.invalidateEpoch();
        check(clock.generation() == epoch + 1 && clock.now() == frozen,
                "invalidation retains pause and advances only the epoch");
        clock.pause(false);
        nanos.addAndGet(20_000_000L);
        check(clock.now() == frozen + 20_000_000L, "resume excludes paused duration");
        clock.pause(true);
        nanos.addAndGet(1_000_000_000L);
        clock.nextEpoch();
        long afterReset = clock.now();
        nanos.addAndGet(10_000_000L);
        check(clock.now() == afterReset + 10_000_000L && afterReset >= frozen,
                "session reset resumes without moving time backwards");
        System.out.println("Production pause-aware GunTime clock contracts passed");
    }
}
