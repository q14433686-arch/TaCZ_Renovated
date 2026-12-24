package com.tacz.guns.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.advancement.GunRefitTrigger;
import com.tacz.guns.advancement.TargetHitTrigger;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 1.2.0 批4：对齐姊妹 {@code CommonRegistry#onSetupEvent} 里的两个进度触发器注册（{@code tacz:target_hit} / {@code tacz:gun_refit}）。
 * NeoForge 走 DeferredRegister（对 {@code Registries.TRIGGER_TYPE}），在模组构造期注册。
 */
public final class ModCriteria {
    public static final DeferredRegister<CriterionTrigger<?>> TRIGGER_TYPES =
            DeferredRegister.create(Registries.TRIGGER_TYPE, GunMod.MOD_ID);

    public static final DeferredHolder<CriterionTrigger<?>, TargetHitTrigger> TARGET_HIT =
            TRIGGER_TYPES.register("target_hit", () -> TargetHitTrigger.INSTANCE);
    public static final DeferredHolder<CriterionTrigger<?>, GunRefitTrigger> GUN_REFIT =
            TRIGGER_TYPES.register("gun_refit", () -> GunRefitTrigger.INSTANCE);

    private ModCriteria() {
    }
}