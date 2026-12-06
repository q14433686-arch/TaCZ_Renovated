package com.tacz.guns.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * 清除「受击无敌间隔」，让同一 tick 内的多段伤害都能落实。
 *
 * <h2>为什么需要这个工具类</h2>
 * <p>霰弹枪一次击发是<b>多颗弹丸各自结算</b>，连发武器的相邻两发也可能落在同一
 * tick 内。原版默认有受击无敌间隔，不清除的话第一发之后的伤害会被静默吞掉，
 * 表现就是「霰弹枪伤害完全不对」「连发时对方一次只受击一次」。</p>
 *
 * <p>本类从 26.3 线移植（26.3 为 {@code hurtServer} 的新闸门而写）。<b>26.2 的伤害闸门
 * 机制与 26.3 不同，本线必须只清 26.2 真正在用的那个字段</b>：</p>
 * <ul>
 *   <li><b>26.2</b>：{@code Entity#invulnerableTime}（本线既有写法，见
 *       {@code EntityKineticBullet#tacAttackEntity}、{@code ExplodeUtil}、
 *       {@code IMeleeWeapon}）。本类在 26.2 上的语义 = {@code entity.invulnerableTime = 0}，
 *       行为与改造前<b>逐字节等价</b>，只是收口到一处。</li>
 *   <li><b>26.3</b>：{@code LivingEntity#hurtServer} 改用
 *       {@code damageCooldownTime}（public）+ {@code lastHurt}（protected）双字段，
 *       {@code invulnerableTime} 对生物完全失效（对应源码与证据见
 *       {@code docs/records/PHASE_A_SEMANTIC_PORT_20261206.md}）。</li>
 * </ul>
 *
 * <p><b>26.2 上不得写入 {@code damageCooldownTime} / {@code lastHurt}</b>：26.3 的
 * {@code damageCooldownTime} 是公开字段，26.2 的同名字段既非同名也非同语义（26.2 走
 * {@code invulnerableTime}），照抄会引入「清了个不存在的闸门」的假修复并掩盖真实回归。
 * 这一条按 {@code AGENTS.md} §3 第 8 条判定为「不适用（上游纪元）」的字段层差异。</p>
 */
public final class DamageCooldownUtil {
    private DamageCooldownUtil() {
    }

    /**
     * 清掉目标当前的受击无敌间隔，使紧接着的一次 {@code hurt} 能够完整结算。
     *
     * <p>每一段伤害之前都要调一次 —— 一次 {@code hurt} 成功后 vanilla 会立刻把
     * {@code invulnerableTime} 重新设回 20，所以多段伤害必须逐段清。</p>
     */
    public static void clear(Entity entity) {
        if (entity == null) {
            return;
        }
        entity.invulnerableTime = 0;
        // 26.2 的生物与 26.3 不同：invulnerableTime 就是全部闸门。
        // 保留类型判断只是为了未来 26.3 语义回移时的显式分叉点，不做空实现。
        if (!(entity instanceof LivingEntity)) {
            return;
        }
    }
}
