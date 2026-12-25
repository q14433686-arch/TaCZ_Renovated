package com.tacz.guns.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.particle.NativeMuzzleEffects;
import com.tacz.guns.client.particle.bedrock.particle.world.WorldEmitterManager;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.21.11 NeoForge 等价于 Fabric WorldRenderEvents.BEFORE_ENTITIES：
 * 在主 pass 的实体提交之前拿到当帧 SubmitNodeCollector，提交枪口烟雾与受光反馈
 *（原生 muzzle FX 的烟团 / SurfaceLights 投影 / Snowstorm 世界发射器）。
 * 晚于实体提交追加的几何会掉到粒子 pass，无法与主 pass 合批。
 */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMuzzleSubmitMixin {
    @WrapMethod(method = "submitEntities")
    private void tacz$muzzleWorldSubmit(PoseStack pose, LevelRenderState state, SubmitNodeCollector out, Operation<Void> original) {
        WorldEmitterManager.getInstance().submitFrame(out, state.cameraRenderState.pos);
        NativeMuzzleEffects.submitWorld(out, pose, state);
        original.call(pose, state, out);
    }
}