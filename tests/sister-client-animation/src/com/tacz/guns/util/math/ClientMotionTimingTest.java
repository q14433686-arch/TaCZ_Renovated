package com.tacz.guns.util.math;

import com.tacz.guns.util.time.ClientGunTime;

/** Runs the production dynamics step without threads or sleeps. */
public final class ClientMotionTimingTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        ClientGunTime.now = 10_000;
        ClientGunTime.paused = false;
        ClientGunTime.generation = 0;
        SecondOrderDynamics dynamics = new SecondOrderDynamics(0.5f, 1.2f, 0.5f, 0, false);
        dynamics.update(1);
        dynamics.advance();
        float active = dynamics.get();
        check(Float.isFinite(active) && active != 0, "active dynamics step");
        ClientGunTime.setPaused(true);
        dynamics.update(2);
        for (int i = 0; i < 100; i++) dynamics.advance();
        check(dynamics.get() == active, "paused worker does not advance");
        dynamics.reset(0);
        check(dynamics.get() == 0, "reset immediately drops stale motion even while paused");
        ClientGunTime.setPaused(false);
        dynamics.advance();
        check(dynamics.get() == 0, "reset clears target and velocity");
        dynamics.reset(Float.NaN);
        check(dynamics.get() == 0, "non-finite reset is sanitized");
        dynamics.update(Float.POSITIVE_INFINITY);
        dynamics.advance();
        check(Float.isFinite(dynamics.get()), "non-finite input cannot poison sample");

        PerlinNoise noise = new PerlinNoise(-1, 1, 10);
        float before = noise.getValue();
        ClientGunTime.setPaused(true);
        ClientGunTime.advance(50_000);
        check(noise.getValue() == before, "noise remains stable during pause");
        ClientGunTime.invalidateEpoch();
        check(Float.isFinite(noise.getValue()), "noise remains finite after player epoch change");
        PerlinNoise zeroPeriod = new PerlinNoise(-1, 1, 0);
        check(Float.isFinite(zeroPeriod.getValue()), "zero period does not divide by zero");
        System.out.println("Production motion pause and reset tests passed with deterministic stepping");
    }
}
