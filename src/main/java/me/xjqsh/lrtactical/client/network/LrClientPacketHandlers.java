package me.xjqsh.lrtactical.client.network;

import me.xjqsh.lrtactical.init.ModCapabilities;
import me.xjqsh.lrtactical.network.ServerMessageCustomCooldown;
import me.xjqsh.lrtactical.network.ServerMessageSyncLrPack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;

/**
 * LR 的 S2C 客户端落地处理（仅经 {@code LrClientBridge} 反射调用）。
 * 本类是 LR 包内唯一允许引用 {@code net.minecraft.client} 的网络处理类。
 */
public final class LrClientPacketHandlers {
    private LrClientPacketHandlers() {
    }

    private static LocalPlayer currentPlayer(Connection source) {
        LocalPlayer player = Minecraft.getInstance().player;
        return source != null && source.isConnected() && player != null && player.connection != null
                && player.connection.getConnection() == source ? player : null;
    }

    /** Install the current connection's LR indexes before refreshing creative contents. */
    public static void onSyncLrPack(ServerMessageSyncLrPack message, Connection source) {
        if (currentPlayer(source) == null) {
            return;
        }
        // The integrated server already owns the shared singleton; do not overwrite it.
        if (!source.isMemoryConnection()) {
            message.applyToLocalIndexes();
        }
        // The TaCZ and LR packets can arrive in either order, especially with chunked sync.
        com.tacz.guns.client.network.ClientPacketHandlers.refreshCreativeTabContents();
    }

    /** 分类冷却：只落到本地玩家的客户端冷却表（非权威，仅驱动遮罩渲染）。 */
    public static void onCustomCooldown(ServerMessageCustomCooldown message, Connection source) {
        LocalPlayer player = currentPlayer(source);
        if (player == null) {
            return;
        }
        var cooldowns = ModCapabilities.coolDowns(player);
        if (message.duration() <= 0) {
            cooldowns.removeCooldown(message.id());
        } else {
            cooldowns.addCooldown(message.id(), message.duration());
        }
    }
}
