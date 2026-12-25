package me.xjqsh.lrtactical.client.network;

import me.xjqsh.lrtactical.client.animation.LrThirdPersonAnimation;
import me.xjqsh.lrtactical.client.audio.ICustomSoundSupplier;
import me.xjqsh.lrtactical.client.camera.ScreenShakeState;
import me.xjqsh.lrtactical.client.renderer.item.FlashShieldItemRenderer;
import me.xjqsh.lrtactical.init.ModCapabilities;
import me.xjqsh.lrtactical.item.FlashShieldItem;
import me.xjqsh.lrtactical.network.ServerMessageCustomCooldown;
import me.xjqsh.lrtactical.network.ServerMessageCustomSound;
import me.xjqsh.lrtactical.network.ServerMessageMeleeAnimation;
import me.xjqsh.lrtactical.network.ServerMessageScreenShake;
import me.xjqsh.lrtactical.network.ServerMessageShieldFeedback;
import me.xjqsh.lrtactical.network.ServerMessageSyncLrPack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * LR 的 S2C 客户端落地处理（仅经 {@code LrClientBridge} 反射调用）。
 * 本类是 LR 包内唯一允许引用 {@code net.minecraft.client} 的网络处理类。
 */
public final class LrClientPacketHandlers {
    private LrClientPacketHandlers() {
    }

    /** 索引同步：单机（memory connection）跳过——本地已有服务端数据（refab 同语义）。 */
    public static void onSyncLrPack(ServerMessageSyncLrPack message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        boolean remoteConnection = player.connection.getConnection() != null
                && !player.connection.getConnection().isMemoryConnection();
        if (!remoteConnection) {
            return;
        }
        message.applyToLocalIndexes();
    }

    /** 分类冷却：只落到本地玩家的客户端冷却表（非权威，仅驱动遮罩渲染）。 */
    public static void onCustomCooldown(ServerMessageCustomCooldown message) {
        LocalPlayer player = Minecraft.getInstance().player;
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

    /** display 里声明的音效键：客户端查自己的 display 再本地播放。 */
    public static void onCustomSound(ServerMessageCustomSound message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ICustomSoundSupplier supplier = switch (message.kind()) {
            case MELEE -> me.xjqsh.lrtactical.client.resource.LrClientAssetsManager.INSTANCE
                    .getMeleeDisplay(message.displayId());
            case THROWABLE -> me.xjqsh.lrtactical.client.resource.LrClientAssetsManager.INSTANCE
                    .getThrowableDisplay(message.displayId());
        };
        if (supplier == null) {
            return;
        }
        Identifier sound = supplier.getSound(message.key());
        if (sound == null) {
            return;
        }
        player.level().playLocalSound(message.pos().x, message.pos().y, message.pos().z,
                SoundEvent.createVariableRangeEvent(sound), SoundSource.PLAYERS,
                message.volume(), message.pitch(), false);
    }

    /** 其他玩家的近战攻击第三人称动画。 */
    public static void onMeleeAnimation(ServerMessageMeleeAnimation message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.level() == null) {
            return;
        }
        if (player.level().getEntity(message.entityId()) instanceof AbstractClientPlayer attacker
                && attacker != player) {
            LrThirdPersonAnimation.onAttack(attacker, message.action(), message.combo());
        }
    }

    /** 闪光盾受击/破防：触发本地 Lua 状态机动画。 */
    public static void onShieldFeedback(ServerMessageShieldFeedback message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        var stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof FlashShieldItem)) {
            return;
        }
        var renderer = com.tacz.guns.client.renderer.item.BuiltinItemRendererRegistry.INSTANCE.get(stack.getItem());
        if (renderer instanceof com.tacz.guns.client.renderer.item.AnimateGeoItemRenderer<?, ?> animated) {
            animated.triggerAnimation(stack, message.kind().getTrigger());
        }
    }

    /** 爆炸屏幕震动（纯视觉层，由客户端 tick 衰减）。 */
    public static void onScreenShake(ServerMessageScreenShake message) {
        ScreenShakeState.start(message.durationTicks(), message.radius(), message.amplitude(), message.origin());
    }
}