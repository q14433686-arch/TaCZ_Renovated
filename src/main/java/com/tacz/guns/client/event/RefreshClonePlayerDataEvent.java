package com.tacz.guns.client.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.util.DelayedTask;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.lang.ref.WeakReference;

/**
 * 当玩家跨越维度时，客户端需要刷新一次玩家的配件属性缓存
 */
public class RefreshClonePlayerDataEvent {
    /**
     * 上一次见到的本地玩家实例，用于检测「玩家对象被替换」。
     *
     * <p>用弱引用，避免在切服/退出后仍attach住旧的 LocalPlayer。</p>
     */
    private static WeakReference<LocalPlayer> lastPlayer = new WeakReference<>(null);

    /**
     * Drive delayed client work and refresh attachment data after a player replacement.
     * NeoForge 21.11 does emit {@code ClientPlayerNetworkEvent.Clone} in handleRespawn;
     * that event cancels old actions immediately. This tick-based observer is retained
     * for the deliberately delayed inventory-dependent refresh and as a fallback if a
     * player is replaced through another path. Deferred work rechecks player and level.
     */
    public static void onClientTick(Minecraft client) {
        try {
            detectPlayerSwap(client);
        } catch (Exception e) {
            GunMod.LOGGER.error("Failed to detect local player swap", e);
        }
        if (client.level != null && client.isPaused()) {
            return;
        }
        try {
            DelayedTask.tick();
        } catch (Exception e) {
            DelayedTask.clear();
            GunMod.LOGGER.error(e.getMessage(), e);
        }
    }

    private static void detectPlayerSwap(Minecraft client) {
        LocalPlayer current = client.player;
        LocalPlayer previous = lastPlayer.get();
        if (current == previous) {
            return;
        }
        lastPlayer = new WeakReference<>(current);
        // Fallback for a player replacement even if a platform lifecycle event was missed.
        ClientGunTimeLifecycle.cancelPlayerActions(previous);
        if (current == null || previous == null) {
            // null -> 玩家：首次进入世界，PlayerEnterWorld 已负责初始化，这里不重复。
            // 玩家 -> null：退出世界，无需处理。
            return;
        }
        // 走到这里说明玩家实例被替换了（重生 / 跨维度），与原 CLONE 事件语义一致。
        // 同样延迟 10 tick：此刻背包还没同步完，立即读枪械数据会拿不到配件。
        var level = client.level;
        DelayedTask.add(() -> {
            if (client.player == current && client.level == level) {
                IGunOperator.fromLivingEntity(current).initialData();
            }
        }, 10);
    }
}
