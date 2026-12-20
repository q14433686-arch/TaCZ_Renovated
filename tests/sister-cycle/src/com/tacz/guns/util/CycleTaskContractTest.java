package com.tacz.guns.util;

import com.tacz.guns.util.time.GunTime;
import java.util.concurrent.atomic.AtomicInteger;

/** Deterministic production scheduler contract with a fake monotonic game clock. */
public final class CycleTaskContractTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static void reset() { CycleTaskHelper.clear(); GunTime.resetForTest(); }
    public static void main(String[] args) {
        reset();
        AtomicInteger calls = new AtomicInteger();
        CycleTaskHelper.addCycleTask(() -> { calls.incrementAndGet(); return true; }, 1000, 100, 2);
        for (int time : new int[]{100, 200, 300, 400, 500, 600, 700, 800, 900, 999}) {
            GunTime.now = time; CycleTaskHelper.tick();
            check(calls.get() == 0, "delay elapsed early at " + time);
        }
        GunTime.running = false; GunTime.now = 1000; CycleTaskHelper.tick();
        check(calls.get() == 0, "paused scheduler must not execute callbacks");
        GunTime.running = true; CycleTaskHelper.tick();
        check(calls.get() == 1, "delay boundary triggers exactly once");
        GunTime.now = 1099; CycleTaskHelper.tick();
        check(calls.get() == 1, "second cycle is not early");
        GunTime.now = 1100; CycleTaskHelper.tick();
        check(calls.get() == 2, "second cycle at exact boundary");
        GunTime.now = 5000; CycleTaskHelper.tick();
        check(calls.get() == 2, "cycle limit terminates task");

        reset(); calls.set(0);
        CycleTaskHelper.addCycleTask(() -> { calls.incrementAndGet(); return false; }, 0, 5);
        check(calls.get() == 1, "zero delay calls immediately");
        GunTime.now = 500; CycleTaskHelper.tick();
        check(calls.get() == 1, "false stops repeated callbacks");
        CycleTaskHelper.addCycleTask(() -> { calls.incrementAndGet(); return true; }, 100, 1, 0);
        GunTime.now = 1000; CycleTaskHelper.tick();
        check(calls.get() == 1, "zero cycles do not execute");

        reset(); calls.set(0);
        CycleTaskHelper.addCycleTask(() -> { calls.incrementAndGet(); return true; }, 25, 0, -1);
        GunTime.now = 250; CycleTaskHelper.tick();
        check(calls.get() == 64, "zero period is bounded to 64 catch-up cycles per tick");
        // ClientGunTimeLifecycle also changes the shared visual epoch on a local
        // player clone. That must not cancel a different player's server tasks.
        GunTime.generation++; GunTime.now = 251; CycleTaskHelper.tick();
        check(calls.get() == 65, "a client visual epoch change must not clear server work");
        CycleTaskHelper.clear(); GunTime.now = 1000; CycleTaskHelper.tick();
        check(calls.get() == 65, "server scheduler clear invalidates pending work");

        reset(); calls.set(0);
        CycleTaskHelper.addCycleTask(() -> { calls.incrementAndGet(); CycleTaskHelper.clear(); return true; }, 50, 10, -1);
        CycleTaskHelper.addCycleTask(() -> { calls.addAndGet(100); return true; }, 50, 10, -1);
        GunTime.now = 50; CycleTaskHelper.tick();
        check(calls.get() == 1, "clear inside one callback invalidates the in-flight snapshot");
        GunTime.now = 100; CycleTaskHelper.tick();
        check(calls.get() == 1, "reentrant clear must not requeue the running callback");

        reset(); calls.set(0);
        GunTime.now = Long.MAX_VALUE - 3;
        CycleTaskHelper.addCycleTask(() -> { calls.incrementAndGet(); return true; }, 10, 1, 1);
        GunTime.now = Long.MAX_VALUE - 1; CycleTaskHelper.tick();
        check(calls.get() == 0, "large delays must not overflow into immediate execution");
        GunTime.now = Long.MAX_VALUE; CycleTaskHelper.tick();
        check(calls.get() == 1, "saturated deadline executes once at the clock limit");

        reset(); calls.set(0);
        CycleTaskHelper.addCycleTask(() -> {
            calls.incrementAndGet();
            CycleTaskHelper.addCycleTask(() -> { calls.addAndGet(10); return false; }, 0, 1);
            return false;
        }, 50, 10, 1);
        GunTime.now = 50; CycleTaskHelper.tick();
        check(calls.get() == 11, "nested scheduling executes safely without corrupting iteration");
        CycleTaskHelper.tick();
        check(calls.get() == 11, "completed nested tasks do not reappear");
        System.out.println("Production server cycle timing contracts passed with a fake clock");
    }
}
