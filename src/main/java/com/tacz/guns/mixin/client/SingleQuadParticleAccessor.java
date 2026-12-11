package com.tacz.guns.mixin.client;

import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 取 {@code SingleQuadParticle} 的受保护 alpha 字段，供 {@link com.tacz.guns.client.particle.HitSurfaceParticleSpawner}
 * 在 spawn 后按 display 配置钳制 alpha。
 *
 * <p>姊妹仓用 Fabric {@code accessWidener} 放开这些受保护成员；本线（NeoForge）不引入 access widener，
 * 只对这一个字段做最小可见性放宽，不触及其他成员。
 */
@Mixin(SingleQuadParticle.class)
public interface SingleQuadParticleAccessor {
    @Accessor("alpha")
    float tacz$getAlpha();

    @Accessor("alpha")
    void tacz$setAlpha(float value);
}
