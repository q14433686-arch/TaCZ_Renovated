package me.xjqsh.lrtactical.enchantment;

import me.xjqsh.lrtactical.EquipmentMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;

/**
 * 「背刺」附魔（上游 {@code ModEnchantment.BACKSTAB} + {@code CriticalHitEventHandler}）。
 *
 * <h2>规则（与上游一致）</h2>
 * 攻击者眼睛 → 目标中心的<b>水平</b>方向，与目标的朝向 {@code getForward()} 夹角 ≤ 45° 即视为从背后命中：
 * 强制暴击，倍率 = 原版倍率（跳劈 1.5，否则 1.0）+ 等级 × 0.25。
 *
 * <h2>挂接点</h2>
 * 原版攻击通过 NeoForge {@code CriticalHitEvent}；自定义近战用同一事件，
 * 而不使用 Fabric 线为缺少该事件所写的 mixin。
 *
 * <p>附魔本体是数据驱动的（{@code data/lrtactical/enchantment/backstab.json}）；
 * 数据包里没有它时 {@link #level} 返回 0，一切照旧。
 */
public final class Backstab {
    public static final ResourceKey<Enchantment> KEY = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, "backstab"));

    /** 上游判定角（度）。 */
    private static final double MAX_ANGLE = 45.0;

    private Backstab() {
    }

    /**
     * Preserve original LR event behavior for vanilla and custom melee attacks.
     * NeoForge also posts vanilla attack events when the strength is not full;
     * the sister Fabric {@code canCriticalAttack} wrapper is short-circuited then.
     */
    public static void onCriticalHit(net.neoforged.neoforge.event.entity.player.CriticalHitEvent event) {
        Player player = event.getEntity();
        int level = level(player, player.getMainHandItem());
        if (level > 0 && isBehind(player, event.getTarget())) {
            event.setCriticalHit(true);
            event.setDamageMultiplier(event.getVanillaMultiplier() + level * 0.25F);
        }
    }

    public static int level(Entity holder, ItemStack weapon) {
        if (weapon.isEmpty()) {
            return 0;
        }
        return holder.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(KEY)
                .map(enchantment -> EnchantmentHelper.getItemEnchantmentLevel(enchantment, weapon))
                .orElse(0);
    }

    public static boolean isBehind(Entity attacker, Entity target) {
        Vec3 toTarget = target.position().add(0, target.getBbHeight() / 2F, 0).subtract(attacker.getEyePosition());
        toTarget = new Vec3(toTarget.x, 0, toTarget.z);
        Vec3 forward = target.getForward();
        double lengths = toTarget.length() * forward.length();
        if (lengths < 1.0E-7) {
            return false;
        }
        double cos = Math.max(-1.0, Math.min(1.0, toTarget.dot(forward) / lengths));
        return Math.toDegrees(Math.acos(cos)) <= MAX_ANGLE;
    }

    /**
     * @param vanillaCritical 不考虑背刺时这一击是否已是原版暴击
     * @return 背刺生效时的伤害倍率；不生效时返回 0（调用方按原逻辑处理）
     */
    public static float multiplier(Player attacker, Entity target, boolean vanillaCritical) {
        int level = level(attacker, attacker.getMainHandItem());
        if (level <= 0 || !isBehind(attacker, target)) {
            return 0F;
        }
        return (vanillaCritical ? 1.5F : 1.0F) + level * 0.25F;
    }
}
