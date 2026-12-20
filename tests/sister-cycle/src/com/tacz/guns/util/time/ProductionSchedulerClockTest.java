package com.tacz.guns.util.time;

import com.tacz.guns.util.CycleTaskHelper;
import java.util.concurrent.atomic.AtomicInteger;

/** Real shared GunTime + scheduler, exercising pause and client-style epoch changes without a game. */
public final class ProductionSchedulerClockTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        CycleTaskHelper.clear();
        GunTime.setPaused(false);
        try {
            AtomicInteger calls = new AtomicInteger();
            CycleTaskHelper.addCycleTask(() -> { calls.incrementAndGet(); return true; }, 20, 10, 2);
            GunTime.setPaused(true);
            long frozen = GunTime.nowMillis();
            Thread.sleep(80);
            CycleTaskHelper.tick();
            check(GunTime.nowMillis() == frozen && calls.get() == 0,
                    "real shared clock freezes scheduled work during a pause");
            long epoch = GunTime.epoch();
            GunTime.invalidateEpoch(); // same hook used for a local player clone
            CycleTaskHelper.tick();
            check(GunTime.epoch() == epoch + 1 && calls.get() == 0 && !GunTime.shouldTick(),
                    "clone-style invalidation preserves pause and the server task");
            GunTime.resetEpoch(); // same hook used for a client session ending
            check(GunTime.shouldTick() && GunTime.nowMillis() >= frozen,
                    "session reset resumes without moving the shared clock backwards");
            Thread.sleep(35);
            CycleTaskHelper.tick();
            check(calls.get() == 2, "server task survives visual epoch changes and finishes after resume");
            CycleTaskHelper.addCycleTask(() -> { calls.incrementAndGet(); return true; }, 0, 1, -1);
            check(calls.get() == 3, "zero-delay task executes once immediately");
            CycleTaskHelper.clear(); // same scheduler action used on server stop
            Thread.sleep(10);
            CycleTaskHelper.tick();
            check(calls.get() == 3, "server stop-style clear removes all pending work");
        } finally {
            GunTime.setPaused(false);
            CycleTaskHelper.clear();
        }
        System.out.println("Production shared clock and scheduler passed pause/epoch/clear integration without a game");
    }
}
