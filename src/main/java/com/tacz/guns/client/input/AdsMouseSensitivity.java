package com.tacz.guns.client.input;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.client.other.KeepingItemRenderer;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.config.client.ZoomConfig;
import com.tacz.guns.util.math.MathUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;

/**
 * Single ADS mouse scale so vanilla {@code MouseHandler#turnPlayer} and Punchy's
 * own {@code LocalPlayer#turn} path cannot double-apply or skip the MDV curve.
 */
public final class AdsMouseSensitivity {
    private static final ThreadLocal<Boolean> APPLYING = ThreadLocal.withInitial(() -> false);

    private AdsMouseSensitivity() {
    }

    public static void turn(LocalPlayer player, double yaw, double pitch, Operation<Void> original) {
        if (Boolean.TRUE.equals(APPLYING.get())) {
            original.call(player, yaw, pitch);
            return;
        }
        APPLYING.set(true);
        try {
            ItemStack kept = KeepingItemRenderer.getRenderer().getCurrentItem();
            ItemStack mainHandItem = kept != null && !kept.isEmpty() ? kept : player.getMainHandItem();
            IGun iGun = IGun.getIGunOrNull(mainHandItem);
            if (iGun == null) {
                original.call(player, yaw, pitch);
                return;
            }
            // 1.2.0：倍率统一走 IGun#getAimingZoom（原先在此处按瞄具/机瞄自行推算）。
            float zoomLevel = iGun.getAimingZoom(mainHandItem);
            Minecraft minecraft = Minecraft.getInstance();
            float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            float progress = IClientPlayerGunOperator.fromLocalPlayer(player).getClientAimingProgress(partialTick);
            if (progress <= 0.0f) {
                progress = IGunOperator.fromLivingEntity(player).getSynAimingProgress();
            }
            double sensitivityMultiplier = ZoomConfig.ZOOM_SENSITIVITY_BASE_MULTIPLIER.get();
            sensitivityMultiplier = 1 + (sensitivityMultiplier - 1) * progress;
            double originalFov = minecraft.options.fov().get();
            double currentFov = MathUtil.magnificationToFov(1 + (zoomLevel - 1) * progress, originalFov);
            double coefficient = ZoomConfig.SCREEN_DISTANCE_COEFFICIENT.get();
            double denominator = MathUtil.zoomSensitivityRatio(currentFov, originalFov, coefficient) * sensitivityMultiplier;
            original.call(player, yaw * denominator, crawlPitch(player, pitch, denominator));
        } finally {
            APPLYING.set(false);
        }
    }

    private static double crawlPitch(LocalPlayer player, double pitch, double denominator) {
        double finalPitch = pitch * denominator;
        if (!player.isSwimming() && player.getPose() == Pose.SWIMMING) {
            // 仰角正负是反的；1.2.0 起阈值由 SyncConfig 提供（原先硬编码 45 / 30）。
            float playerPitch = -player.getXRot();
            if (playerPitch > com.tacz.guns.config.sync.SyncConfig.CRAWL_MAX_UP_ANGLE.get()) {
                finalPitch = Math.max(finalPitch, 0);
            }
            if (playerPitch < -com.tacz.guns.config.sync.SyncConfig.CRAWL_MAX_DOWN_ANGLE.get()) {
                finalPitch = Math.min(finalPitch, 0);
            }
        }
        return finalPitch;
    }
}
