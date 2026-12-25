package com.tacz.guns.client.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.client.particle.BulletHoleParticle;
import com.tacz.guns.init.ModParticles;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/** 粒子工厂登记（NeoForge 26.4：DependentDeferredRegister.ParticleProviders）。仅由 {@code GunModClient} 调用。 */
public final class ParticleFactories {
    private ParticleFactories() {
    }

    public static void register(IEventBus modBus) {
        var particles = DependentDeferredRegister.createParticleProviders(GunMod.MOD_ID);
        particles.registerProvider(ModParticles.BULLET_HOLE, BulletHoleParticle.Provider::new);
        particles.register(modBus);
    }
}
