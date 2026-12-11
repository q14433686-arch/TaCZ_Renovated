package com.tacz.guns.client.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.client.event.BeforeRenderHandEvent;
import com.tacz.guns.api.client.event.RenderItemInHandBobEvent;
import com.tacz.guns.api.client.event.SwapItemWithOffHand;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.client.animation.screen.RefitTransform;
import com.tacz.guns.client.input.AimKey;
import com.tacz.guns.client.input.ConfigKey;
import com.tacz.guns.client.input.CrawlKey;
import com.tacz.guns.client.input.FireSelectKey;
import com.tacz.guns.client.input.InspectKey;
import com.tacz.guns.client.input.InteractKey;
import com.tacz.guns.client.input.MeleeKey;
import com.tacz.guns.client.input.RefitKey;
import com.tacz.guns.client.input.ReloadKey;
import com.tacz.guns.client.input.ShootKey;
import com.tacz.guns.client.input.ZoomKey;
import com.tacz.guns.client.sound.SoundPlayManager;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientPauseChangeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Game-bus client listeners. Revalidated against NeoForge 26.2.0.64:
 * ClientTickEvent / RenderFrameEvent / ViewportEvent / InputEvent.
 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class ClientGameEvents {
    private ClientGameEvents() {
    }

    @SubscribeEvent
    public static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        ClientGunTimeLifecycle.reconcile(mc);
        // Disconnect/clearClientLevel can run nested ticks while the old player still exists.
        if (ClientGunTimeLifecycle.isWorldEnding(mc)) {
            return;
        }
        RefreshClonePlayerDataEvent.onClientTick(mc);
        if (mc.player != null && mc.player.isDeadOrDying()) {
            ClientGunTimeLifecycle.cancelPlayerActions(mc.player);
        }
        // NeoForge client tick events also fire while a single-player world is paused.
        if (mc.level != null && mc.isPaused()) {
            return;
        }
        InventoryEvent.onPlayerChangeSelect(mc, false);
        TickAnimationEvent.tickAnimation(mc);
        AimKey.onAimHoldingPreInput(mc);
        ShootKey.autoShoot(mc, false);
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (ClientGunTimeLifecycle.isWorldEnding(mc) || mc.level != null && mc.isPaused()) {
            return;
        }
        InventoryEvent.onPlayerChangeSelect(mc, true);
        com.tacz.guns.client.gui.overlay.DisplayCaseLockHint.tick(mc);
        TickAnimationEvent.tickAnimation(mc);
        AimKey.onAimHoldingPreInput(mc);
        AimKey.cancelAim(mc);
        ShootKey.autoShoot(mc, true);
        SoundPlayManager.onClientTick(mc);
    }

    @SubscribeEvent
    public static void onRenderFramePre(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        // 1.2 的计时口径：客户端动画/准星计时只走 ClientGunTime（暂停感知 + 会话清理），
        // 不再直接读 System.currentTimeMillis()；世界正在卸载的这一帧一律不推进，
        // 否则退出世界瞬间会把上一条时间轴带进下个存档。
        ClientGunTimeLifecycle.reconcile(mc);
        if (!ClientGunTimeLifecycle.isWorldEnding(mc)) {
            RefitTransform.tickInterpolation(event);
            if (mc.level == null || !mc.isPaused()) {
                TickAnimationEvent.tickAnimation(event);
            }
            RenderCrosshairEvent.onRenderTick(event);
        }
    }

    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        AtomicBoolean hideHud = new AtomicBoolean();
        PreventsHotbarEvent.onRenderHotbarEvent(hideHud);
        if (hideHud.get()) {
            event.setCanceled(true);
            return;
        }
        if (VanillaGuiLayers.CROSSHAIR.equals(event.getName())
                && RenderCrosshairEvent.shouldHideVanillaCrosshair()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        // Sister GunInputHandler parity: an empty-hand use press on a display case pops the
        // lock/unlock hint (vanilla suppresses the feedback when the press is consumed).
        if (event.getAction() == org.lwjgl.glfw.GLFW.GLFW_PRESS) {
            var mc = Minecraft.getInstance();
            if (mc.player != null && !mc.player.isSpectator()
                    && event.getKey() == mc.options.keyUse.getKey().getValue()) {
                com.tacz.guns.client.gui.overlay.DisplayCaseLockHint.onEmptyHandUse(mc);
            }
        }
        ConfigKey.onOpenConfig(event);
        CrawlKey.onCrawlPress(event);
        FireSelectKey.onFireSelectKeyPress(event);
        InspectKey.onInspectPress(event);
        InteractKey.onInteractKeyPress(event);
        MeleeKey.onMeleeKeyPress(event);
        RefitKey.onRefitPress(event);
        ReloadKey.onReloadPress(event);
        ZoomKey.onZoomKeyPress(event);
    }

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Post event) {
        AimKey.onAimPress(event);
        FireSelectKey.onFireSelectMousePress(event);
        InteractKey.onInteractMousePress(event);
        MeleeKey.onMeleeMousePress(event);
        ReloadKey.onMousePress(event);
        ZoomKey.onZoomMousePress(event);
    }

    @SubscribeEvent
    public static void onClickInput(InputEvent.InteractionKeyMappingTriggered event) {
        ClientPreventGunClick.onClickInput(event);
    }

    @SubscribeEvent
    public static void onComputeCamera(ViewportEvent.ComputeCameraAngles event) {
        CameraSetupEvent.applyLevelCameraAnimation(event);
        CameraSetupEvent.applyCameraRecoil(event);
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        CameraSetupEvent.applyScopeMagnification(event);
        CameraSetupEvent.applyGunModelFovModifying(event);
    }

    @SubscribeEvent
    public static void onComputeMovementFov(ComputeFovModifierEvent event) {
        CameraSetupEvent.onComputeMovementFov(event);
    }

    @SubscribeEvent
    public static void onBeforeHand(BeforeRenderHandEvent event) {
        CameraSetupEvent.applyItemInHandCameraAnimation(event);
    }

    @SubscribeEvent
    public static void onHandBobView(RenderItemInHandBobEvent.BobView event) {
        FirstPersonRenderGunEvent.cancelItemInHandViewBobbing(event);
    }

    @SubscribeEvent
    public static void onGunFire(GunFireEvent event) {
        CameraSetupEvent.initialCameraRecoil(event);
        FirstPersonRenderGunEvent.onGunFire(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void dispatchRenewMuzzleParticles(GunFireEvent event) {
        if (!event.isCanceled()) com.tacz.guns.client.particle.MuzzleParticleDispatcher.onShot(event);
    }

    @SubscribeEvent
    public static void onEntityHurt(EntityHurtByGunEvent.Post event) {
        ClientHitMark.onEntityHurt(event);
        PlayerHurtByGunEvent.onPlayerHurtByGun(event);
    }

    @SubscribeEvent
    public static void onEntityKill(EntityKillByGunEvent event) {
        ClientHitMark.onEntityKill(event);
    }

    @SubscribeEvent
    public static void onSwap(SwapItemWithOffHand event) {
        InventoryEvent.onPlayerSwapMainHand(event);
    }

    @SubscribeEvent
    public static void onPauseChanged(ClientPauseChangeEvent.Post event) {
        ClientGunTimeLifecycle.onPauseChanged(event);
    }

    @SubscribeEvent
    public static void onPlayerClone(ClientPlayerNetworkEvent.Clone event) {
        ClientGunTimeLifecycle.onClone(event);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientGunTimeLifecycle.onLoggingOut(event);
        InventoryEvent.onPlayerLoggedOut(event);
        CommonNetworkCacheEvent.onClientPlayerLoggingOut(event);
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        PlayerEnterWorld.onPlayerEnterWorld(event);
    }

    @SubscribeEvent
    public static void onPlayerTickPre(PlayerTickEvent.Pre event) {
        ReloadKey.autoReload(event);
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?, ?> event) {
        RenderHeadShotAABB.onRenderEntity(event);
    }

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        var camera = event.getLevelRenderState().cameraRenderState.pos;
        com.tacz.guns.client.particle.bedrock.particle.world.WorldEmitterManager.getInstance()
                .submitLevelParticles(event.getSubmitNodeCollector(), camera);
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        TooltipEvent.onTooltip(event.getItemStack(), event.getFlags(), event.getToolTip());
    }
}
