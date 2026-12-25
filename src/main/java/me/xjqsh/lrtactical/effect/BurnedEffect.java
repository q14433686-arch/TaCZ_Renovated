package me.xjqsh.lrtactical.effect;

import me.xjqsh.lrtactical.init.ModEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * 易燃（{@code lrtactical:flammable}），燃烧瓶的火焰云施加。移植自上游 {@code BurnedEffect}。
 *
 * <ul>
 *   <li>每 20 tick 检查一次：正在燃烧且剩余火焰时间不足 40 tick 时续 40 tick；</li>
 *   <li>火焰伤害倍率（0 级 ×2.0，每级 +0.5）见 {@link #modifyFireDamage}。</li>
 * </ul>
 *
 * <p>26.3 不再提供上游的 {@code fillEffectCures}。本候选只在原版 clear-all / selective
 * consume effect 的移除范围内保护本效果；命令、直接移除与自然过期不受影响。
 * 其他模组绕过这两种 consume effect 的自定义解药不在此范围，实际事件和 mixin 尚待验证。
 */
public class BurnedEffect extends MobEffect {
    public BurnedEffect(int color) {
        super(MobEffectCategory.HARMFUL, color);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity.isOnFire()) {
            int remaining = entity.getRemainingFireTicks();
            if (remaining < 40) {
                entity.setRemainingFireTicks(remaining + 40);
            }
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    /**
     * 供 NeoForge {@code LivingDamageEvent.Pre} 调用：火焰类伤害且带易燃时放大。
     * 该事件在吸收生命值处理之前；姊妹 Fabric mixin 在吸收之后修改伤害，二者并不等价。
     */
    public static float modifyFireDamage(LivingEntity entity, DamageSource source, float dmg) {
        if (source.is(DamageTypeTags.IS_FIRE)) {
            MobEffectInstance effect = entity.getEffect(ModEffects.FLAMMABLE);
            if (effect != null) {
                return dmg * fireDamageMultiplier(effect.getAmplifier());
            }
        }
        return dmg;
    }

    /** 火焰伤害倍率：0 级为 200%，此后每级 +50%（与上游 {@code EntityHurtEventHandler} 一致）。 */
    public static float fireDamageMultiplier(int amplifier) {
        return 2.0f + amplifier * 0.5f;
    }
}
