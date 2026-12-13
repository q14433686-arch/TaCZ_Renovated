package me.xjqsh.lrtactical.init;

import com.google.common.collect.MapMaker;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import me.xjqsh.lrtactical.capability.CustomItemCoolDowns;
import net.minecraft.world.entity.player.Player;

import java.util.Map;

/**
 * Per-player transient LR cooldown and combat state.
 *
 * <p>Separate client/server tables retain the established side separation. Every table
 * uses weak identity keys: Minecraft entities compare by network ID, which can be reused
 * across sides or by a replacement player. Guava's weak keys compare object identity.
 *
 * <p>Both values strongly reference their player, so weak keys alone cannot collect an
 * entry. Normal server clone/logout and client leave/world changes remove old entries
 * explicitly; exceptional paths that bypass these callbacks are not guaranteed to clean up.
 * Values and their contents are not made thread-safe by the concurrent maps.
 */
public final class ModCapabilities {
    /** 服务端侧的玩家冷却表。 */
    private static final Map<Player, CustomItemCoolDowns> SERVER_COOL_DOWNS =
            new MapMaker().weakKeys().makeMap();

    /** 客户端侧的玩家冷却表。与服务端<b>必须分开</b>，理由见类注释。 */
    private static final Map<Player, CustomItemCoolDowns> CLIENT_COOL_DOWNS =
            new MapMaker().weakKeys().makeMap();

    private ModCapabilities() {
    }

    /** 等价于 NeoForge 的 {@code player.getData(CUSTOM_COOLDOWN)}。 */
    public static CustomItemCoolDowns coolDowns(Player player) {
        Map<Player, CustomItemCoolDowns> map =
                player.level().isClientSide() ? CLIENT_COOL_DOWNS : SERVER_COOL_DOWNS;
        synchronized (map) {
            return map.computeIfAbsent(player, CustomItemCoolDowns::new);
        }
    }

    /**
     * 【本轮修复】驱动所有冷却计时器。
     *
     * <h2>为什么非有不可 —— 「一局只能用一次手雷」的根因</h2>
     * {@link CustomItemCoolDowns} 完全照抄原版 {@code ItemCooldowns} 的设计：
     * 靠自身的 {@code tickCount} 自增来判断冷却是否到期，
     * 而 {@code tickCount} <b>只在 {@code tick()} 里 ++</b>。
     *
     * <p>上游有一个 {@code capability/TickHandler}，用 NeoForge 的
     * {@code PlayerTickEvent.Pre} 每 tick 调一次 {@code getData(...).tick()}。
     * <b>移植时这个类整个漏掉了</b>，也没有任何替代调用方 —— 于是：
     * <ol>
     *   <li>{@code tickCount} 永远停在 0；</li>
     *   <li>{@code addCooldown} 写入的 {@code endTime = 0 + cooldown} 永远大于它；</li>
     *   <li>{@code getCooldownPercent} 恒 &gt; 0 → {@code isOnCooldown} <b>恒为 true</b>；</li>
     *   <li>{@code ThrowableItem#use} 里那句 {@code if (!onCooldown) startUsingItem(hand)}
     *       永远不执行 → 再也进不了「按住准备」状态，自然也就投不出去。</li>
     * </ol>
     *
     * <p>这精确对应用户观察到的三个现象：
     * <b>①</b> 一局游戏里手雷只能用一次；
     * <b>②</b> 换另一颗、一百颗都不行（冷却按 {@code cooldown_category} 记，
     * 与「是哪一颗物品」无关，正是本类存在的意义）；
     * <b>③</b> 小退可以恢复（玩家对象重建，map 里换成一份全新的、cooldowns 为空的实例）。
     *
     * <h2>为什么挂在 {@code PlayerTickEvent.START}</h2>
     * refab 侧等价通道（其 PlayerMixin 在
     * {@code Player#tick} 的 HEAD/TAIL 各发一次 START/END），
     * 且 {@code START} 正对应上游用的 {@code PlayerTickEvent.Pre}，语义一致。
     * 该 mixin 目标是 {@code Player}，故<b>客户端与服务端的玩家都会触发</b> ——
     * 配合上面的按端分表，两侧各自的实例都恰好每游戏刻走一次。
     */
    public static void init() {
        // WP-LR2：refab 自建 PlayerTickEvent.START → NeoForge 原生 PlayerTickEvent.Pre
        // （WP07 C 映射表已验证的对应；双端玩家均触发，配合按端分表各 tick 一次）。
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Pre event) -> {
            coolDowns(event.getEntity()).tick();
            combatProperties(event.getEntity()).tick();
        });

        // Clone exposes the old player, unlike PlayerRespawnEvent. The replacement gets
        // its own identity-keyed state, so do not erase it if another listener populated it.
        // This also runs for the End return path, matching the prior transient reset policy.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone event) -> {
            if (event.getOriginal() instanceof net.minecraft.server.level.ServerPlayer oldPlayer) {
                discardServerPlayer(oldPlayer);
            }
        });
        // Both values retain their player, so a weak key alone cannot clean up on logout.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                discardServerPlayer(player);
            }
        });
        // PlayerTickEvent also visits remote players. Their states need explicit
        // cleanup when the client stops tracking them, not only when the local player changes.
        NeoForge.EVENT_BUS.addListener((EntityLeaveLevelEvent event) -> {
            if (event.getLevel().isClientSide() && event.getEntity() instanceof Player player) {
                discardClientPlayer(player);
            }
        });
    }

    private static void discardServerPlayer(Player player) {
        synchronized (SERVER_COOL_DOWNS) {
            SERVER_COOL_DOWNS.remove(player);
        }
        synchronized (SERVER_COMBAT) {
            SERVER_COMBAT.remove(player);
        }
    }

    /**
     * Called from the client tick to discard stale local and remote states after a
     * player/world change. Individual client entity leaves are also handled above.
     * @param current the local player, or null after leaving a world
     */
    public static void onClientPlayerTick(Player current) {
        Player previous = lastClientPlayer;
        net.minecraft.world.level.Level previousLevel = lastClientLevel;
        net.minecraft.world.level.Level currentLevel = current == null ? null : current.level();
        if (current == previous && currentLevel == previousLevel) {
            return;
        }
        lastClientPlayer = current;
        lastClientLevel = currentLevel;
        if (previous != null && (previous != current || previousLevel != currentLevel)) {
            discardClientPlayer(previous);
        }
        if (previousLevel != null && previousLevel != currentLevel) {
            // Dropping a ClientLevel may not emit a leave for every remote player.
            // Do not discard new-level states already installed before this tick.
            synchronized (CLIENT_COOL_DOWNS) {
                CLIENT_COOL_DOWNS.keySet().removeIf(player -> player.level() == previousLevel);
            }
            synchronized (CLIENT_COMBAT) {
                CLIENT_COMBAT.keySet().removeIf(player -> player.level() == previousLevel);
            }
        }
    }

    /** A late leave for an old player must not erase an equal-ID replacement. */
    private static void discardClientPlayer(Player player) {
        synchronized (CLIENT_COOL_DOWNS) {
            CLIENT_COOL_DOWNS.remove(player);
        }
        synchronized (CLIENT_COMBAT) {
            CLIENT_COMBAT.remove(player);
        }
    }

    /**
     * Strongly retained only until the next client tick notices logout/replacement.
     * A weak reference could disappear before that tick while remote-player values
     * still retain the old level, hiding the world transition from the cleanup.
     */
    private static Player lastClientPlayer;
    private static net.minecraft.world.level.Level lastClientLevel;

    // ---------------- 近战状态机 ----------------

    /** 服务端侧的近战状态。 */
    private static final Map<Player, me.xjqsh.lrtactical.capability.CombatProperties> SERVER_COMBAT =
            new MapMaker().weakKeys().makeMap();

    /** 客户端侧的近战状态。同样<b>必须与服务端分开</b>，理由见类注释。 */
    private static final Map<Player, me.xjqsh.lrtactical.capability.CombatProperties> CLIENT_COMBAT =
            new MapMaker().weakKeys().makeMap();

    /**
     * 等价于 NeoForge 的 {@code player.getData(COMBAT_PROPERTIES)}。
     *
     * <p>两端都有各自的实例：客户端那份负责本地位移与 HUD 读数，
     * 服务端那份是<b>权威冷却与真实结算</b>。两者独立计时，允许一两 tick 偏差
     * （{@code preAttack} 在服务端已宽限 1 tick 抵消网络延迟）。
     */
    public static me.xjqsh.lrtactical.capability.CombatProperties combatProperties(Player player) {
        Map<Player, me.xjqsh.lrtactical.capability.CombatProperties> map =
                player.level().isClientSide() ? CLIENT_COMBAT : SERVER_COMBAT;
        synchronized (map) {
            return map.computeIfAbsent(player, me.xjqsh.lrtactical.capability.CombatProperties::new);
        }
    }
}
