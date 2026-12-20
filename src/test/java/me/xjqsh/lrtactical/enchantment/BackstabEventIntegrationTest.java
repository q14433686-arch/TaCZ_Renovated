package me.xjqsh.lrtactical.enchantment;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Uses the real registered listener, event bus, item and datapack registry with
 * unconstructed probe entities. This does not execute Player.attack or a world tick.
 */
@ExtendWith(EphemeralTestServerProvider.class)
class BackstabEventIntegrationTest {
    private static final class ProbePlayer extends ServerPlayer {
        float charge;
        float lastPartial = Float.NaN;
        ItemStack weapon;
        RegistryAccess registries;

        private ProbePlayer() { super(null, null, null, null); } // Never invoked: see allocate().
        @Override public float getAttackStrengthScale(float partial) { lastPartial = partial; return charge; }
        @Override public ItemStack getMainHandItem() { return weapon; }
        @Override public RegistryAccess registryAccess() { return registries; }
    }

    private static final class ProbeTarget extends ArmorStand {
        private ProbeTarget() { super(null, null); } // Never invoked: see allocate().
        @Override public Vec3 getForward() { return new Vec3(0, 0, 1); }
    }

    private record Fixture(ProbePlayer attacker, ProbeTarget target) {}

    private static <T> T allocate(Class<T> type) throws ReflectiveOperationException {
        Class<?> unsafe = Class.forName("sun.misc.Unsafe");
        var singleton = unsafe.getDeclaredField("theUnsafe");
        singleton.setAccessible(true);
        return type.cast(unsafe.getMethod("allocateInstance", Class.class).invoke(singleton.get(null), type));
    }

    private static void entityField(Entity entity, String name, Object value) throws ReflectiveOperationException {
        var field = Entity.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(entity, value);
    }

    private static Fixture fixture(MinecraftServer server) throws Exception {
        var attacker = allocate(ProbePlayer.class);
        var target = allocate(ProbeTarget.class);
        attacker.registries = server.registryAccess();
        attacker.weapon = new ItemStack(Items.IRON_SWORD);
        attacker.weapon.enchant(attacker.registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Backstab.KEY), 2);
        entityField(attacker, "position", new Vec3(0, 0, 0));
        entityField(attacker, "eyeHeight", 1.62F);
        entityField(target, "position", new Vec3(0, 0, 2));
        entityField(target, "dimensions", EntityDimensions.fixed(0.6F, 1.8F));
        assertEquals(2, Backstab.level(attacker, attacker.weapon));
        assertTrue(Backstab.isBehind(attacker, target));
        return new Fixture(attacker, target);
    }

    @Test void unmarkedEventsUseTheFullChargeBoundaryOnTheRealBus(MinecraftServer server) throws Exception {
        var f = fixture(server);
        for (float charge : new float[]{0F, 0.9F}) {
            f.attacker.charge = charge;
            var weak = CommonHooks.fireCriticalHit(f.attacker, f.target, false, 1F);
            assertFalse(weak.isCriticalHit(), "charge=" + charge);
            assertEquals(1F, weak.getDamageMultiplier());
            assertEquals(0.5F, f.attacker.lastPartial);
        }
        f.attacker.charge = Math.nextUp(0.9F);
        var full = CommonHooks.fireCriticalHit(f.attacker, f.target, false, 1F);
        assertTrue(full.isCriticalHit(), "the real HIGH-priority subscriber must be registered");
        assertEquals(1.5F, full.getDamageMultiplier());
        assertFalse(full.isVanillaCritical());
        assertEquals(1F, full.getVanillaMultiplier());
    }

    @Test void customMeleeUsesTheRealBusAndLeavesLaterListenersInControl(MinecraftServer server) throws Exception {
        var f = fixture(server);
        f.attacker.charge = 0F;
        var seen = new AtomicInteger();
        Consumer<CriticalHitEvent> later = event -> {
            if (event.getEntity() == f.attacker && event.getTarget() == f.target) {
                seen.incrementAndGet();
                assertTrue(event.isCriticalHit());
                assertEquals(1.5F, event.getDamageMultiplier());
                event.setDamageMultiplier(1.75F);
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, CriticalHitEvent.class, later);
        try {
            var result = Backstab.fireMeleeCritical(f.attacker, f.target, false);
            assertEquals(1, seen.get());
            assertTrue(result.isCriticalHit());
            assertFalse(result.isVanillaCritical());
            assertEquals(1F, result.getVanillaMultiplier());
            assertEquals(1.75F, result.getDamageMultiplier());
        } finally {
            NeoForge.EVENT_BUS.unregister(later);
        }
    }

    @Test void nestedUnmarkedEventDoesNotBorrowTheCustomExemption(MinecraftServer server) throws Exception {
        var f = fixture(server);
        f.attacker.charge = 0F;
        var calls = new AtomicInteger();
        Consumer<CriticalHitEvent> nested = event -> {
            if (event.getEntity() == f.attacker && calls.getAndIncrement() == 0) {
                var ordinary = CommonHooks.fireCriticalHit(f.attacker, f.target, false, 1F);
                assertFalse(ordinary.isCriticalHit());
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, CriticalHitEvent.class, nested);
        try {
            assertTrue(Backstab.fireMeleeCritical(f.attacker, f.target, false).isCriticalHit());
            assertEquals(2, calls.get());
        } finally {
            NeoForge.EVENT_BUS.unregister(nested);
        }
    }

    @Test void nestedCustomEventsRestoreTheOuterIdentityOnTheRealBus(MinecraftServer server) throws Exception {
        var f = fixture(server);
        f.attacker.charge = 0F;
        var calls = new AtomicInteger();
        Consumer<CriticalHitEvent> nested = event -> {
            if (event.getEntity() == f.attacker && calls.getAndIncrement() == 0) {
                assertTrue(Backstab.fireMeleeCritical(f.attacker, f.target, false).isCriticalHit());
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, CriticalHitEvent.class, nested);
        try {
            assertTrue(Backstab.fireMeleeCritical(f.attacker, f.target, false).isCriticalHit());
            assertEquals(2, calls.get());
        } finally {
            NeoForge.EVENT_BUS.unregister(nested);
        }
    }
}
