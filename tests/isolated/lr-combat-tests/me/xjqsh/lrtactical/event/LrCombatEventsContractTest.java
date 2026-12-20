package me.xjqsh.lrtactical.event;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import me.xjqsh.lrtactical.api.item.ICustomItem;
import me.xjqsh.lrtactical.effect.BurnedEffect;
import me.xjqsh.lrtactical.enchantment.Backstab;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Production listeners, effect and backstab against synthetic events, entities and registries. */
class LrCombatEventsContractTest {
    @AfterEach void resetEventBus() { NeoForge.EVENT_BUS.reset(); }

    private static final class Custom implements ICustomItem {
        public Identifier getId(ItemStack stack) { return new Identifier(stack.id); }
        public void setId(ItemStack stack, Identifier id) { throw new UnsupportedOperationException(); }
        public boolean isSame(ItemStack a, ItemStack b) {
            return b.getItem() instanceof Custom && Objects.equals(a.id, b.id);
        }
    }
    private static Player attacker() {
        var player = new Player(false);
        player.eyes = new Vec3(0, 1, 0);
        player.hand = new ItemStack(new Object(), "weapon");
        player.hand.enchantmentLevel = 2;
        return player;
    }
    private static Entity target() {
        var target = new Entity();
        target.position = new Vec3(0, 0, 2);
        return target;
    }

    @Test void anvilRejectsDifferentCustomIds() {
        var carrier = new Custom();
        var event = new AnvilUpdateEvent(new ItemStack(carrier, "knife"), new ItemStack(carrier, "bat"));
        LrCombatEvents.onAnvilUpdate(event);
        assertTrue(event.isCanceled());
    }

    @Test void anvilLeavesSameOrNonCustomMaterialsToThePlatform() {
        var carrier = new Custom();
        for (var event : new AnvilUpdateEvent[] {
                new AnvilUpdateEvent(new ItemStack(carrier, "knife"), new ItemStack(carrier, "knife")),
                new AnvilUpdateEvent(new ItemStack(carrier, "knife"), new ItemStack(new Object(), "material")),
                new AnvilUpdateEvent(new ItemStack(new Object(), "material"), new ItemStack(carrier, "knife")) }) {
            LrCombatEvents.onAnvilUpdate(event);
            assertFalse(event.isCanceled());
        }
    }

    @Test void flammableMultipliesOnlyFireWithTheEffect() {
        var entity = new LivingEntity();
        entity.flammable = new MobEffectInstance(2);
        var fire = new LivingDamageEvent.Pre(entity, new DamageSource(true), 4F);
        LrCombatEvents.onLivingDamage(fire);
        assertEquals(12F, fire.getNewDamage());
        var other = new LivingDamageEvent.Pre(entity, new DamageSource(false), 4F);
        LrCombatEvents.onLivingDamage(other);
        assertEquals(4F, other.getNewDamage());
        entity.flammable = null;
        var noEffect = new LivingDamageEvent.Pre(entity, new DamageSource(true), 4F);
        LrCombatEvents.onLivingDamage(noEffect);
        assertEquals(4F, noEffect.getNewDamage());
    }

    @Test void flammableFireRenewalRequiresBurningAndTheScheduledTick() {
        var effect = new BurnedEffect(0);
        var entity = new LivingEntity();
        var level = new ServerLevel();
        entity.fireTicks = 20;
        assertTrue(effect.applyEffectTick(level, entity, 0));
        assertEquals(20, entity.fireTicks);
        entity.burning = true;
        assertTrue(effect.applyEffectTick(level, entity, 0));
        assertEquals(60, entity.fireTicks);
        entity.fireTicks = 40;
        effect.applyEffectTick(level, entity, 0);
        assertEquals(40, entity.fireTicks);
        assertTrue(effect.shouldApplyEffectTickThisTick(40, 0));
        assertFalse(effect.shouldApplyEffectTickThisTick(39, 0));
    }

    @Test void backstabUsesBehindGeometryAndTheOriginalCriticalMultiplier() {
        var attacker = attacker();
        var target = target();
        var normal = new CriticalHitEvent(attacker, target, 1F, false);
        LrCombatEvents.onCriticalHit(normal);
        assertTrue(normal.isCriticalHit());
        assertEquals(1.5F, normal.getDamageMultiplier());
        var vanillaCrit = new CriticalHitEvent(attacker, target, 1.5F, true);
        LrCombatEvents.onCriticalHit(vanillaCrit);
        assertEquals(2F, vanillaCrit.getDamageMultiplier());
    }

    @Test void backstabDoesNotApplyFromFrontWithoutLevelOrWithoutRegistryEntry() {
        var attacker = attacker();
        var target = target();
        target.forward = new Vec3(0, 0, -1);
        var front = new CriticalHitEvent(attacker, target, 1F, false);
        LrCombatEvents.onCriticalHit(front);
        assertFalse(front.isCriticalHit());
        target.forward = new Vec3(0, 0, 1);
        attacker.hand.enchantmentLevel = 0;
        attacker.lastAttackStrengthPartial = Float.NaN;
        var zero = new CriticalHitEvent(attacker, target, 1F, false);
        LrCombatEvents.onCriticalHit(zero);
        assertFalse(zero.isCriticalHit());
        assertTrue(Float.isNaN(attacker.lastAttackStrengthPartial), "unenchanted events need no charge query");
        attacker.hand.enchantmentLevel = 2;
        attacker.enchantmentAvailable = false;
        var missing = new CriticalHitEvent(attacker, target, 1F, false);
        LrCombatEvents.onCriticalHit(missing);
        assertFalse(missing.isCriticalHit());
    }

    @Test void vanillaBackstabRequiresTheSisterFullChargeBoundary() {
        var attacker = attacker();
        var target = target();
        for (float charge : new float[]{0F, 0.5F, 0.9F, Float.NaN}) {
            attacker.attackCharge = charge;
            var weak = new CriticalHitEvent(attacker, target, 1F, false);
            LrCombatEvents.onCriticalHit(weak);
            assertFalse(weak.isCriticalHit(), "charge=" + charge);
            assertEquals(1F, weak.getDamageMultiplier());
            assertEquals(0.5F, attacker.lastAttackStrengthPartial);
        }
        attacker.attackCharge = Math.nextUp(0.9F);
        var full = new CriticalHitEvent(attacker, target, 1F, false);
        LrCombatEvents.onCriticalHit(full);
        assertTrue(full.isCriticalHit());
        assertEquals(1.5F, full.getDamageMultiplier());
        attacker.attackCharge = 0F;
        var alreadyCritical = new CriticalHitEvent(attacker, target, 1.5F, true);
        LrCombatEvents.onCriticalHit(alreadyCritical);
        assertTrue(alreadyCritical.isCriticalHit(), "do not undo another producer's critical status");
        assertEquals(1.5F, alreadyCritical.getDamageMultiplier());
    }

    @Test void lrCustomMeleeBackstabDoesNotRequireVanillaCharge() {
        var attacker = attacker();
        var target = target();
        attacker.attackCharge = 0F;
        NeoForge.EVENT_BUS.listener = raw -> {
            var event = (CriticalHitEvent) raw;
            LrCombatEvents.onCriticalHit(event);
            assertTrue(event.isCriticalHit());
            assertEquals(1.5F, event.getDamageMultiplier());
            event.setDamageMultiplier(1.75F); // a later listener retains control
        };
        var result = Backstab.fireMeleeCritical(attacker, target, false);
        assertTrue(result.isCriticalHit());
        assertEquals(1.75F, result.getDamageMultiplier());
        assertEquals(1, NeoForge.EVENT_BUS.posts);
    }

    @Test void nestedVanillaEventCannotBorrowTheCustomMeleeExemption() {
        var attacker = attacker();
        var target = target();
        attacker.attackCharge = 0F;
        NeoForge.EVENT_BUS.listener = raw -> {
            var nestedVanilla = new CriticalHitEvent(attacker, target, 1F, false);
            LrCombatEvents.onCriticalHit(nestedVanilla);
            assertFalse(nestedVanilla.isCriticalHit());
            LrCombatEvents.onCriticalHit((CriticalHitEvent) raw);
        };
        assertTrue(Backstab.fireMeleeCritical(attacker, target, false).isCriticalHit());
    }

    @Test void nestedCustomMeleeRestoresTheOuterEventIdentity() {
        var attacker = attacker();
        var target = target();
        attacker.attackCharge = 0F;
        var depth = new AtomicInteger();
        NeoForge.EVENT_BUS.listener = raw -> {
            if (depth.getAndIncrement() == 0) {
                assertTrue(Backstab.fireMeleeCritical(attacker, target, false).isCriticalHit());
            }
            LrCombatEvents.onCriticalHit((CriticalHitEvent) raw);
        };
        assertTrue(Backstab.fireMeleeCritical(attacker, target, false).isCriticalHit());
        assertEquals(2, NeoForge.EVENT_BUS.posts);
    }

    @Test void failedCustomDispatchClearsTheEventIdentity() {
        var attacker = attacker();
        var target = target();
        attacker.attackCharge = 0F;
        var captured = new AtomicReference<CriticalHitEvent>();
        var expected = new IllegalStateException("listener failed");
        NeoForge.EVENT_BUS.listener = raw -> {
            captured.set((CriticalHitEvent) raw);
            throw expected;
        };
        assertSame(expected, assertThrows(IllegalStateException.class,
                () -> Backstab.fireMeleeCritical(attacker, target, false)));
        LrCombatEvents.onCriticalHit(captured.get());
        assertFalse(captured.get().isCriticalHit());
    }

    @Test void customEventIdentityIsConfinedToTheDispatchThread() {
        var attacker = attacker();
        var target = target();
        attacker.attackCharge = 0F;
        var otherThreadCritical = new AtomicReference<Boolean>();
        NeoForge.EVENT_BUS.listener = raw -> {
            var event = (CriticalHitEvent) raw;
            var worker = new Thread(() -> {
                LrCombatEvents.onCriticalHit(event);
                otherThreadCritical.set(event.isCriticalHit());
            });
            worker.start();
            try {
                worker.join(5_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError(e);
            }
            assertFalse(worker.isAlive());
            assertEquals(Boolean.FALSE, otherThreadCritical.get());
            LrCombatEvents.onCriticalHit(event);
        };
        assertTrue(Backstab.fireMeleeCritical(attacker, target, false).isCriticalHit());
    }

    @Test void backstabConeAndDegenerateDirectionAreBounded() {
        var attacker = attacker();
        var target = target();
        double inside = Math.toRadians(40), outside = Math.toRadians(50);
        target.forward = new Vec3(Math.sin(inside), 0, Math.cos(inside));
        assertTrue(Backstab.isBehind(attacker, target));
        target.forward = new Vec3(Math.sin(outside), 0, Math.cos(outside));
        assertFalse(Backstab.isBehind(attacker, target));
        target.position = new Vec3(0, 0, 0);
        assertFalse(Backstab.isBehind(attacker, target));
    }

    @Test void listenersAreDeclaredForTheModAndCriticalPriorityIsHigh() throws Exception {
        assertEquals("tacz", LrCombatEvents.class.getAnnotation(EventBusSubscriber.class).modid());
        assertEquals(EventPriority.HIGH, LrCombatEvents.class.getMethod("onCriticalHit", CriticalHitEvent.class)
                .getAnnotation(SubscribeEvent.class).priority());
        assertNotNull(LrCombatEvents.class.getMethod("onAnvilUpdate", AnvilUpdateEvent.class)
                .getAnnotation(SubscribeEvent.class));
        assertNotNull(LrCombatEvents.class.getMethod("onLivingDamage", LivingDamageEvent.Pre.class)
                .getAnnotation(SubscribeEvent.class));
    }
}
