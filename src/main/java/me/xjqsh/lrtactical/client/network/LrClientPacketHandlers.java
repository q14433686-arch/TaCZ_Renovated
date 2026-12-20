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

    /** Local prediction only; common combat state invokes this through the dedicated-safe bridge. */
    public static void playLocalAttackSound(net.minecraft.world.entity.player.Player player,
                                            me.xjqsh.lrtactical.api.melee.MeleeAction action,
                                            net.minecraft.world.phys.Vec3 origin) {
        if (player != Minecraft.getInstance().player || origin == null) {
            return;
        }
        me.xjqsh.lrtactical.api.LrTacticalAPI.getMeleeDisplay(player.getMainHandItem())
                .map(display -> display.getSound(action.getId()))
                .ifPresent(soundId -> player.level().playLocalSound(origin.x, origin.y, origin.z,
                        net.minecraft.sounds.SoundEvent.createVariableRangeEvent(soundId),
                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F, false));
    }

    public static void onCustomSound(me.xjqsh.lrtactical.network.ServerMessageCustomSound message, Connection source) {
        LocalPlayer player = currentPlayer(source);
        var pos = message.pos();
        if (player == null || pos == null || !Double.isFinite(pos.x) || !Double.isFinite(pos.y)
                || !Double.isFinite(pos.z) || !Float.isFinite(message.volume()) || !Float.isFinite(message.pitch())
                || message.volume() < 0 || message.volume() > 32 || message.pitch() <= 0 || message.pitch() > 4) {
            return;
        }
        var assets = me.xjqsh.lrtactical.client.resource.LrClientAssetsManager.INSTANCE;
        me.xjqsh.lrtactical.client.audio.ICustomSoundSupplier supplier = switch (message.kind()) {
            case MELEE -> assets.getMeleeDisplay(message.displayId());
            case THROWABLE -> assets.getThrowableDisplay(message.displayId());
        };
        if (supplier == null) {
            return;
        }
        var sound = supplier.getSound(message.key());
        if (sound != null) {
            player.level().playLocalSound(pos.x, pos.y, pos.z,
                    net.minecraft.sounds.SoundEvent.createVariableRangeEvent(sound),
                    net.minecraft.sounds.SoundSource.PLAYERS, message.volume(), message.pitch(), false);
        }
    }

    public static void onMeleeAnimation(me.xjqsh.lrtactical.network.ServerMessageMeleeAnimation message, Connection source) {
        LocalPlayer player = currentPlayer(source);
        if (player != null && player.level().getEntity(message.entityId()) instanceof net.minecraft.client.player.AbstractClientPlayer attacker
                && attacker != player) {
            me.xjqsh.lrtactical.client.animation.LrThirdPersonAnimation.onAttack(attacker, message.action(), message.combo());
        }
    }

    public static void onScreenShake(me.xjqsh.lrtactical.network.ServerMessageScreenShake message, Connection source) {
        if (currentPlayer(source) != null) {
            me.xjqsh.lrtactical.client.camera.ScreenShake.start(message.time(), message.radius(), message.amplitude(), message.position());
        }
    }

    public static void onShieldFeedback(me.xjqsh.lrtactical.network.ServerMessageShieldFeedback message, Connection source) {
        LocalPlayer player = currentPlayer(source);
        if (player == null) {
            return;
        }
        var stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof me.xjqsh.lrtactical.item.FlashShieldItem)) {
            return;
        }
        var renderer = com.tacz.guns.client.renderer.item.BuiltinItemRendererRegistry.INSTANCE.get(stack.getItem());
        if (renderer instanceof com.tacz.guns.client.renderer.item.AnimateGeoItemRenderer<?, ?> animated) {
            animated.triggerAnimation(stack, message.kind().getTrigger());
        }
    }
}
