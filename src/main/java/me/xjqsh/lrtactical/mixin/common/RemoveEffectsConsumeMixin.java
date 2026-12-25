package me.xjqsh.lrtactical.mixin.common;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.xjqsh.lrtactical.effect.EffectCureProtection;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.consume_effects.RemoveStatusEffectsConsumeEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The selective consume-effect path has the same cure boundary as milk. */
@Mixin(RemoveStatusEffectsConsumeEffect.class)
public abstract class RemoveEffectsConsumeMixin {
    @WrapOperation(method = "apply", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;removeEffect(Lnet/minecraft/core/Holder;)Z"))
    private boolean lrtactical$protectFlammable(LivingEntity user, Holder<MobEffect> effect,
                                                 Operation<Boolean> original) {
        return EffectCureProtection.duringConsume(user, () -> original.call(user, effect));
    }
}
