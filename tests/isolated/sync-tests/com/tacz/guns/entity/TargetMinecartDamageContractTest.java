package com.tacz.guns.entity;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Tests extracted production dispatch against a controllable superclass, not in-game damage. */
class TargetMinecartDamageContractTest {
    @Test void nonExplosionDelegatesBothPossibleResultsToTheParent() {
        var target = new TargetMinecartFixture();
        var ordinary = new DamageSource(false);
        target.result = false;
        assertFalse(target.forceDestroy(ordinary));
        assertEquals(1, target.calls);
        target.result = true;
        assertTrue(target.forceDestroy(ordinary));
        assertEquals(2, target.calls);
    }

    @Test void explosionNeverRequestsForcedDestructionFromThisHook() {
        var target = new TargetMinecartFixture(); target.result = true;
        assertFalse(target.forceDestroy(new DamageSource(true)));
        assertEquals(0, target.calls);
    }

    @Test void virtualDispatchPreservesTheBaseBehaviorForOtherMinecarts() {
        MinecartBaseFixture target = new TargetMinecartFixture();
        MinecartBaseFixture unrelated = new MinecartBaseFixture();
        target.result = unrelated.result = true;
        assertFalse(target.forceDestroy(new DamageSource(true)));
        assertTrue(unrelated.forceDestroy(new DamageSource(true)));
        assertEquals(0, target.calls); assertEquals(1, unrelated.calls);
    }
}
