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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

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
    // Identity, not a boolean: nested vanilla/foreign events must not inherit the
    // custom LR melee exception. Each dispatch restores the previous thread state.
    private static final ThreadLocal<CriticalHitEvent> LR_MELEE_EVENT = new ThreadLocal<>();

    private Backstab() {
    }

    /**
     * The sister's vanilla-attack hook is short-circuited unless charge is above
     * 0.9, while LR's custom melee path applies backstab independently of charge.
     * NeoForge delays its own {@code onAttack()} reset until after this event;
     * earlier listeners can still alter the charge. Other mods' unmarked custom
     * events are indistinguishable from vanilla and are also subject to the gate.
     */
    public static void onCriticalHit(CriticalHitEvent event) {
        Player player = event.getEntity();
        int level = level(player, player.getMainHandItem());
        if (level <= 0 || (LR_MELEE_EVENT.get() != event && !(player.getAttackStrengthScale(0.5F) > 0.9F))) {
            return;
        }
        if (isBehind(player, event.getTarget())) {
            event.setCriticalHit(true);
            event.setDamageMultiplier(event.getVanillaMultiplier() + level * 0.25F);
        }
    }

    /**
     * The pinned CommonHooks.fireCriticalHit only constructs this event and
     * synchronously posts it. Construct it here so only this identity is exempt
     * from the charge gate, even during nested dispatch. This deliberately does
     * not call the helper: recheck its implementation whenever NeoForge changes.
     */
    public static CriticalHitEvent fireMeleeCritical(Player player, Entity target, boolean vanillaCritical) {
        var event = new CriticalHitEvent(player, target, vanillaCritical ? 1.5F : 1.0F, vanillaCritical);
        var previous = LR_MELEE_EVENT.get();
        LR_MELEE_EVENT.set(event);
        try {
            return NeoForge.EVENT_BUS.post(event);
        } finally {
            if (previous == null) {
                LR_MELEE_EVENT.remove();
            } else {
                LR_MELEE_EVENT.set(previous);
            }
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
