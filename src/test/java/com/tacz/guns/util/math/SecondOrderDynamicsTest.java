package com.tacz.guns.util.math;

import com.tacz.guns.util.time.ClientGunTime;
import com.tacz.guns.util.time.GunTime;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Actual production steps without a scheduled worker or timing-dependent sleeps. */
class SecondOrderDynamicsTest {
    @Test void resetDiscardsTargetAndVelocityFromThePreviousWorld() {
        var dynamics = new SecondOrderDynamics(1f, .5f, 0f, 0f, false);
        dynamics.update(10f);
        dynamics.advance();
        dynamics.advance();
        assertNotEquals(0f, dynamics.get());
        dynamics.reset(3f);
        assertEquals(3f, dynamics.get());
        for (int i = 0; i < 20; i++) dynamics.advance();
        assertEquals(3f, dynamics.get(), "old target or momentum survived reset");
    }

    @Test void nonFiniteInputsCannotPoisonTheNextSession() {
        var dynamics = new SecondOrderDynamics(1f, .5f, 0f, 0f, false);
        dynamics.reset(Float.NaN);
        assertEquals(0f, dynamics.get());
        dynamics.update(Float.POSITIVE_INFINITY);
        for (int i = 0; i < 20; i++) dynamics.advance();
        assertEquals(0f, dynamics.get());
        dynamics.reset(Float.NEGATIVE_INFINITY);
        assertEquals(0f, dynamics.get());
    }

    @Test void clientPauseFreezesStepsWithoutPausingTheAuthoritativeClock() {
        var dynamics = new SecondOrderDynamics(1f, .5f, 0f, 0f, false);
        boolean serverWasRunning = GunTime.shouldTick();
        ClientGunTime.setPaused(true);
        try {
            dynamics.update(10f);
            for (int i = 0; i < 20; i++) dynamics.advance();
            assertEquals(0f, dynamics.get());
            assertEquals(serverWasRunning, GunTime.shouldTick());
        } finally {
            ClientGunTime.setPaused(false);
        }
        dynamics.advance();
        dynamics.advance();
        assertNotEquals(0f, dynamics.get());
    }
}
