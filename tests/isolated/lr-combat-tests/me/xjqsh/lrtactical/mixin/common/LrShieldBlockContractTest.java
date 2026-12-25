package me.xjqsh.lrtactical.mixin.common;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Extracted production event handoff only. No real shield logic, event bus or Mixin runs here. */
class LrShieldBlockContractTest {
    /** 26.4 applyItemBlocking returns Optional<Float>: absent = not blocked by the flash shield, present = blocked amount. */
    private static Float unwrap(CallbackInfoReturnable<Optional<Float>> cir) {
        return cir.result == null ? null : cir.result.orElse(null);
    }
    private final ServerLevel level = new ServerLevel();
    private final LrShieldBlockExtract defender = new LrShieldBlockExtract();
    private final LivingEntity attacker = new LivingEntity();
    private final DamageSource source = new DamageSource(false, attacker);

    @BeforeEach void reset() {
        NeoForge.EVENT_BUS.reset();
        FlashShieldItem.reset();
        defender.proposed = 5F;
    }

    @Test void inapplicableShieldLeavesVanillaPathAlone() {
        defender.proposed = null;
        var callback = defender.apply(level, source, 5F);
        assertFalse(callback.cancelled);
        assertEquals(0, NeoForge.EVENT_BUS.posts);
        assertEquals(0, FlashShieldItem.calls);
    }

    @Test void passiveBlockIsNotMisreportedAsAVanillaActiveShield() {
        var container = new DamageContainer(source, 5F);
        defender.damageContainers.push(container);
        var callback = defender.apply(level, source, 5F);
        var event = NeoForge.EVENT_BUS.last;
        assertTrue(callback.cancelled);
        assertSame(defender, event.entity);
        assertSame(container, event.container);
        assertEquals(5F, event.originalDamage);
        assertFalse(event.getOriginalBlock(), "a passive shield is not vanilla active blocking");
        assertTrue(event.getBlocked(), "the custom shield must still initially propose a block");
        assertEquals(5F, unwrap(callback));
    }

    @Test void listenerCanCancelWithoutDurabilityOrMeleeEffects() {
        var container = new DamageContainer(source, 5F);
        defender.damageContainers.push(container);
        NeoForge.EVENT_BUS.listener = event -> event.setBlocked(false);
        var callback = defender.apply(level, source, 5F);
        assertTrue(callback.cancelled);
        assertEquals(0F, unwrap(callback));
        assertEquals(0, container.applications);
        assertEquals(0, FlashShieldItem.calls);
        assertEquals(0, defender.blockUsingItemCalls);
    }

    @Test void listenerCanReduceBlockAndChooseIndependentDurability() {
        var container = new DamageContainer(source, 5F);
        defender.damageContainers.push(container);
        NeoForge.EVENT_BUS.listener = event -> {
            event.setBlockedDamage(2F);
            event.setShieldDamage(7);
        };
        var callback = defender.apply(level, source, 5F);
        assertEquals(2F, unwrap(callback));
        assertEquals(1, container.applications);
        assertEquals(2F, container.blocked);
        assertEquals(3F, container.getNewDamage());
        assertEquals(7, container.shieldDamage);
        assertEquals(7, FlashShieldItem.appliedDurability);
        assertEquals(2F, FlashShieldItem.appliedBlocked);
        assertEquals(5F, FlashShieldItem.appliedDamage);
        assertEquals(1, defender.blockUsingItemCalls);
        assertFalse(defender.lastFullyBlocked);
        assertSame(attacker, defender.lastAttacker);
    }

    @Test void unspecifiedDurabilityDefaultsToTruncatedBlockedAmount() {
        defender.proposed = 2.75F;
        var callback = defender.apply(level, source, 5F); // no active container: fallback
        assertEquals(2.75F, unwrap(callback));
        assertEquals(2, FlashShieldItem.appliedDurability);
        assertEquals(1, NeoForge.EVENT_BUS.last.container.applications);
        assertEquals(2.25F, NeoForge.EVENT_BUS.last.container.getNewDamage());
    }

    @Test void projectileSkipsMeleePushAndFullBlockIsReported() {
        var projectile = new DamageSource(true, attacker);
        var callback = defender.apply(level, projectile, 5F);
        assertEquals(5F, unwrap(callback));
        assertEquals(0, defender.blockUsingItemCalls);
        assertEquals(1, FlashShieldItem.calls);
        var melee = defender.apply(level, source, 5F);
        assertEquals(5F, unwrap(melee));
        assertEquals(1, defender.blockUsingItemCalls);
        assertTrue(defender.lastFullyBlocked);
    }

    @Test void nonfiniteListenerBlockIsRejectedBeforeSideEffects() {
        NeoForge.EVENT_BUS.listener = event -> event.setBlockedDamage(Float.NaN);
        var callback = defender.apply(level, source, 5F);
        assertEquals(0F, unwrap(callback));
        assertEquals(0, FlashShieldItem.calls);
        assertEquals(0, defender.blockUsingItemCalls);
        assertEquals(0, NeoForge.EVENT_BUS.last.container.applications);
    }

    @Test void listenerCannotBlockMoreThanTheDamagePassedToVanilla() {
        var container = new DamageContainer(source, 5F);
        defender.damageContainers.push(container);
        NeoForge.EVENT_BUS.listener = event -> {
            event.container.setNewDamage(10F);
            event.setBlockedDamage(9F);
        };
        var callback = defender.apply(level, source, 5F);
        assertEquals(5F, unwrap(callback), "vanilla subtracts this from the original method argument");
        assertEquals(5F, container.blocked);
        assertEquals(5, FlashShieldItem.appliedDurability);
        assertDoesNotThrow(() -> container.setNewDamage(5F - unwrap(callback)));
    }

    @Test void listenerSwappingTheHandDoesNotChargeTheReplacementShield() {
        var original = defender.mainHand;
        var replacement = new ItemStack("replacement");
        NeoForge.EVENT_BUS.listener = event -> defender.mainHand = replacement;
        var callback = defender.apply(level, source, 5F);
        assertEquals(5F, unwrap(callback));
        assertSame(replacement, defender.mainHand);
        assertSame(original, FlashShieldItem.appliedStack);
    }

    @Test void proposalAndDurabilityUseTheSameCapturedStackEvenIfGetterChanges() {
        var original = defender.mainHand;
        defender.laterHand = new ItemStack("later getter result");
        var callback = defender.apply(level, source, 5F);
        assertEquals(5F, unwrap(callback));
        assertSame(original, FlashShieldItem.proposedStack);
        assertSame(original, FlashShieldItem.appliedStack);
        assertEquals(1, defender.handReads, "the proposal must not reread the held item");
    }

    @Test void nestedDamageUsesTheCurrentContainerInsteadOfTheOuterOne() {
        var outer = new DamageContainer(source, 5F);
        var inner = new DamageContainer(source, 3F);
        defender.damageContainers.push(outer);
        NeoForge.EVENT_BUS.listener = event -> {
            if (event.container == outer) {
                defender.damageContainers.push(inner);
                defender.proposed = 3F;
                assertEquals(3F, unwrap(defender.apply(level, source, 3F)));
                assertSame(inner, defender.damageContainers.pop());
                defender.proposed = 5F;
            }
        };
        assertEquals(5F, unwrap(defender.apply(level, source, 5F)));
        assertEquals(1, outer.applications);
        assertEquals(1, inner.applications);
        assertEquals(5F, outer.blocked);
        assertEquals(3F, inner.blocked);
    }
}
