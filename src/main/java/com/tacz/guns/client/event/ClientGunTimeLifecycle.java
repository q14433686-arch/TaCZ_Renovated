package com.tacz.guns.client.event;

import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.client.other.KeepingItemRenderer;
import com.tacz.guns.client.animation.screen.RefitTransform;
import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
import com.tacz.guns.client.gui.overlay.KillAmountOverlay;
import com.tacz.guns.client.model.functional.MuzzleFlashRender;
import com.tacz.guns.client.renderer.item.GunItemRendererWrapper;
import com.tacz.guns.client.renderer.other.GunHurtBobTweak;
import com.tacz.guns.util.DelayedTask;
import com.tacz.guns.util.time.ClientGunTime;
import me.xjqsh.lrtactical.client.renderer.JumpSwayUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.client.event.ClientPauseChangeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import java.lang.ref.WeakReference;

/** Client-only pause and session boundaries; authoritative server clocks are untouched. */
@net.neoforged.fml.common.EventBusSubscriber(modid = com.tacz.guns.GunMod.MOD_ID, value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class ClientGunTimeLifecycle {
    private static WeakReference<LocalPlayer> lastEnded = new WeakReference<>(null);
    private static boolean sessionEnded;

    private ClientGunTimeLifecycle() {
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onPauseChanged(ClientPauseChangeEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        ClientGunTime.setPaused(client.level != null && !isWorldEnding(client) && event.isPaused());
    }

    /** Also reconcile when a level is installed/removed without a new pause-change event. */
    public static void tick(Minecraft client) {
        if (sessionEnded && client.level != null && client.player != null && client.player != lastEnded.get()) {
            sessionEnded = false;
            lastEnded = new WeakReference<>(null);
        }
        ClientGunTime.setPaused(client.level != null && !isWorldEnding(client) && client.isPaused());
    }

    /** A teardown can run nested client ticks before Minecraft clears the old player. */
    public static boolean isWorldEnding(Minecraft client) {
        return sessionEnded && (client.player == null || client.player == lastEnded.get());
    }

    public static void cancelPlayerActions(LocalPlayer player) {
        if (player != null) {
            IClientPlayerGunOperator.fromLocalPlayer(player).getDataHolder().cancelPendingActions();
        }
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onClone(ClientPlayerNetworkEvent.Clone event) {
        cancelPlayerActions(event.getOldPlayer());
        // Existing display instances can outlive a local player; discard old shell queues
        // and re-anchor animation runners without changing an active pause state.
        ClientGunTime.invalidateEpoch();
        KeepingItemRenderer.getRenderer().clearKeptItem();
        if (event.getOldPlayer().isDeadOrDying()) {
            LocalPlayerDataHolder.oldAimingProgress = 0;
            resetVisuals();
        }
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        Minecraft client = Minecraft.getInstance();
        endSession(event.getPlayer(), client.level != null);
    }

    /** Invoked at the head of both Minecraft teardown paths, before they drain queued tasks. */
    public static void onWorldCleared(Minecraft client) {
        endSession(client.player, client.level != null);
    }

    private static void endSession(LocalPlayer player, boolean hadLevel) {
        cancelPlayerActions(player);
        if (sessionEnded && (player == null || player == lastEnded.get())) {
            return;
        }
        // NeoForge may fire LoggingOut(null) while creating a world; do not purge a
        // not-yet-started session merely because this event was emitted.
        if (player == null && !hadLevel) {
            return;
        }
        sessionEnded = true;
        lastEnded = new WeakReference<>(player);
        ClientGunTime.resetEpoch();
        LocalPlayerDataHolder.clientClickButtonTimestamp = -1;
        LocalPlayerDataHolder.oldAimingProgress = 0;
        InventoryEvent.onWorldCleared();
        com.tacz.guns.client.network.ClientPacketHandlers.clearPendingGunPackSync();
        com.tacz.guns.resource.network.CommonNetworkCache.INSTANCE.clear();
        com.tacz.guns.client.resource.ClientIndexManager.clear();
        DelayedTask.clear();
        KeepingItemRenderer.getRenderer().clearKeptItem();
        resetVisuals();
    }

    private static void resetVisuals() {
        com.tacz.guns.client.model.papi.RangefinderReadout.clear();
        com.tacz.guns.client.particle.NativeMuzzleEffects.clear();
        RefitTransform.resetTimestamps();
        RenderCrosshairEvent.resetTimestamps();
        KillAmountOverlay.resetTimestamp();
        ClientHitMark.resetTimestamp();
        FirstPersonRenderGunEvent.resetTimestamps();
        CameraSetupEvent.resetTimestamp();
        MuzzleFlashRender.resetTimestamps();
        GunHurtBobTweak.resetTimestamp();
        GunItemRendererWrapper.clearSessionState();
        JumpSwayUtil.resetTimestamps();
    }
}
