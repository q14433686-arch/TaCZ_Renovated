package com.tacz.guns.mixin.client;

import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 26.2 里 {@code SingleQuadParticle#setAlpha(float)} 是 protected（refab 线靠 accessWidener 放开）。
 * 命中粒子的透明度覆盖需要这个入口，本仓用 Mixin Invoker 达到同等效果。
 */
@Mixin(SingleQuadParticle.class)
public interface SingleQuadParticleAccessor {
    @Invoker("setAlpha")
    void tacz$setAlpha(float alpha);
}
