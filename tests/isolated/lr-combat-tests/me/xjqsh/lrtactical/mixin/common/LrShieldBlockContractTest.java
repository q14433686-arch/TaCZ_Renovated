package me.xjqsh.lrtactical.mixin.common;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 26.4 contract for the flash shield at {@code LivingEntity#applyItemBlocking}, which now returns Optional&lt;Float&gt;.
 *
 * <p>The 26.3 event-based tests (LivingShieldBlockEvent, DamageContainer stacking, durability listeners) were retired:
 * sister 26.4 and NeoForge 26.4.0.34-beta no longer provide that flow, and the shield is handled at method entry via
 * FlashShieldItem#tryBlock. The production body is copied verbatim; no Mixin or event bus runs here.
 */
class LrShieldBlockContractTest {
    private final ServerLevel level = new ServerLevel();
    private final LrShieldBlockExtract defender = new LrShieldBlockExtract();
    private final LivingEntity attacker = new LivingEntity();

    @BeforeEach void reset() {
        FlashShieldItem.reset();
        defender.proposed = 5F;
        defender.blockUsingItemCalls = 0;
    }

    /** Absent Optional (null result) = not blocked by the flash shield; present = blocked amount. */
    private static Float blockedAmount(CallbackInfoReturnable<Optional<Float>> cir) {
        return cir.result == null ? null : cir.result.orElse(null);
    }

    @Test void inapplicableShieldLeavesVanillaPathAlone() {
        defender.proposed = null;
        var callback = defender.apply(level, new DamageSource(false, attacker), 5F);
        assertFalse(callback.cancelled);
        assertNull(blockedAmount(callback));
        assertEquals(0, defender.blockUsingItemCalls);
    }

    @Test void fullBlockReturnsThePresentOptionalAndTriggersMeleeBlock() {
        var callback = defender.apply(level, new DamageSource(false, attacker), 5F);
        assertTrue(callback.cancelled);
        assertEquals(5F, blockedAmount(callback));
        assertEquals(1, defender.blockUsingItemCalls);
        assertTrue(defender.lastFullyBlocked);
        assertSame(attacker, defender.lastAttacker);
        assertEquals(5F, defender.lastDamage);
    }

    @Test void partialBlockReportsTheBlockedAmountAndIsNotFullyBlocked() {
        defender.proposed = 2F;
        var callback = defender.apply(level, new DamageSource(false, attacker), 5F);
        assertTrue(callback.cancelled);
        assertEquals(2F, blockedAmount(callback));
        assertEquals(1, defender.blockUsingItemCalls);
        assertFalse(defender.lastFullyBlocked);
    }

    @Test void projectileIsBlockedButDoesNotBounceTheAttacker() {
        defender.proposed = 3F;
        var callback = defender.apply(level, new DamageSource(true, attacker), 5F);
        assertTrue(callback.cancelled);
        assertEquals(3F, blockedAmount(callback));
        assertEquals(0, defender.blockUsingItemCalls);
    }

    @Test void zeroBlockCancelsWithoutAnyMeleeEffect() {
        defender.proposed = 0F;
        var callback = defender.apply(level, new DamageSource(false, attacker), 5F);
        assertTrue(callback.cancelled);
        assertEquals(0F, blockedAmount(callback));
        assertEquals(0, defender.blockUsingItemCalls);
    }

    @Test void nonLivingDirectEntityIsBlockedWithoutBouncing() {
        var callback = defender.apply(level, new DamageSource(false, "not a living entity"), 5F);
        assertTrue(callback.cancelled);
        assertEquals(5F, blockedAmount(callback));
        assertEquals(0, defender.blockUsingItemCalls);
    }
}
