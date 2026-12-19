package me.xjqsh.lrtactical.effect;

import me.xjqsh.lrtactical.init.ModEffects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.consume_effects.ClearAllStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.RemoveStatusEffectsConsumeEffect;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Collection;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Real transformed consume effects, NeoForge removal events and patched removal
 * methods, against an unconstructed entity/level. No world tick or expiry is tested.
 */
@ExtendWith(EphemeralTestServerProvider.class)
class ConsumeEffectIntegrationTest {
    private static final class Probe extends ArmorStand {
        private Probe() { super(null, null); } // Never invoked: see allocate().
        void attachLevel(ServerLevel level) { setLevel(level); }
        @Override protected void onEffectsRemoved(Collection<MobEffectInstance> effects) {
            // An unconstructed entity has no attribute map or passengers. The test
            // concerns removal and its event, not attribute cleanup or packet delivery.
        }
    }

    private static Object allocate(Class<?> type) throws ReflectiveOperationException {
        Class<?> unsafe = Class.forName("sun.misc.Unsafe");
        var field = unsafe.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return unsafe.getMethod("allocateInstance", Class.class).invoke(field.get(null), type);
    }

    private static Probe newProbe() throws ReflectiveOperationException {
        var entity = (Probe) allocate(Probe.class);
        // Only isClientSide() is called on this unconstructed level. No world access.
        entity.attachLevel((ServerLevel) allocate(ServerLevel.class));
        var effects = LivingEntity.class.getDeclaredField("activeEffects");
        effects.setAccessible(true);
        effects.set(entity, new HashMap<>());
        entity.getActiveEffectsMap().put(ModEffects.FLAMMABLE, new MobEffectInstance(ModEffects.FLAMMABLE, 100));
        entity.getActiveEffectsMap().put(ModEffects.BLIND, new MobEffectInstance(ModEffects.BLIND, 100));
        return entity;
    }

    @Test void clearAllConsumePreservesFlammableButDirectRemovalDoesNot(MinecraftServer server) throws Exception {
        assertNotNull(server.registryAccess()); // initialize NeoForge and the effect registrations
        var user = newProbe();
        assertTrue(ClearAllStatusEffectsConsumeEffect.INSTANCE.apply(null, ItemStack.EMPTY, user));
        assertTrue(user.hasEffect(ModEffects.FLAMMABLE));
        assertFalse(user.hasEffect(ModEffects.BLIND));
        assertFalse(EffectCureProtection.isActive(user));
        assertTrue(user.removeEffect(ModEffects.FLAMMABLE)); // outside a consume effect
        assertFalse(user.hasEffect(ModEffects.FLAMMABLE));
    }

    @Test void selectiveConsumeProtectsOnlyFlammable(MinecraftServer server) throws Exception {
        assertNotNull(server.registryAccess());
        var user = newProbe();
        assertFalse(new RemoveStatusEffectsConsumeEffect(ModEffects.FLAMMABLE).apply(null, ItemStack.EMPTY, user));
        assertTrue(user.hasEffect(ModEffects.FLAMMABLE));
        assertTrue(new RemoveStatusEffectsConsumeEffect(ModEffects.BLIND).apply(null, ItemStack.EMPTY, user));
        assertFalse(user.hasEffect(ModEffects.BLIND));
        assertFalse(EffectCureProtection.isActive(user));
        assertTrue(user.removeAllEffects()); // direct clear remains available
        assertFalse(user.hasEffect(ModEffects.FLAMMABLE));
    }
}
