package me.xjqsh.lrtactical.mixin.common;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.xjqsh.lrtactical.effect.EffectCureProtection;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.consume_effects.ClearAllStatusEffectsConsumeEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Milk and other clear-all consume effects preserve LR's flammable effect. */
@Mixin(ClearAllStatusEffectsConsumeEffect.class)
public abstract class ClearAllEffectsConsumeMixin {
    @WrapOperation(method = "apply", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
    private boolean lrtactical$protectFlammable(LivingEntity user, Operation<Boolean> original) {
        return EffectCureProtection.duringConsume(user, () -> original.call(user));
    }
}
