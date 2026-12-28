package com.tacz.guns.client.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.client.event.BeforeRenderHandEvent;
import com.tacz.guns.api.client.event.RenderItemInHandBobEvent;
import com.tacz.guns.api.client.event.SwapItemWithOffHand;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.client.animation.screen.RefitTransform;
import com.tacz.guns.client.gui.overlay.DisplayCaseLockHint;
import com.tacz.guns.client.renderer.crosshair.GunCrosshair;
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
import com.tacz.guns.client.render.scope.ScopePipelinePrewarm;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import com.tacz.guns.client.input.GunInputHandler;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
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
        // 1.2.0：只有客户端入口驱动 GunTime 的暂停标记（姊妹线 START_CLIENT_TICK）。
        ClientGunTimeLifecycle.tick(mc);
        InventoryEvent.onPlayerChangeSelect(mc, false);
        RefreshClonePlayerDataEvent.onClientTick(mc);
        TickAnimationEvent.tickAnimation(mc);
        AimKey.onAimHoldingPreInput(mc);
        ShootKey.autoShoot(mc, false);
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        InventoryEvent.onPlayerChangeSelect(mc, true);
        TickAnimationEvent.tickAnimation(mc);
        AimKey.onAimHoldingPreInput(mc);
        DisplayCaseLockHint.tick(mc);
        AimKey.cancelAim(mc);
        // 1.2.0：原版在失焦/开界面时会清空按键映射而不补发松开事件。
        CrawlKey.cancelLostHold(mc);
        ShootKey.autoShoot(mc, true);
        SoundPlayManager.onClientTick(mc);
        // 26.3：触及 vanilla 管线缓存并处理延迟的编译请求；不代表 Iris/GPU 预热成功。
        ScopePipelinePrewarm.tick(mc);
        // 26.3：枪包同步后的 JEI/REI 轻量重启（RecipeViewerReloadBridge，同帧合并）。
        com.tacz.guns.client.compat.RecipeViewerReloadBridge.tick(mc);
        // A missed external try/finally must not suppress gun submissions indefinitely.
        // A tick can contain multiple frames, so callers still need to release explicitly.
        com.tacz.guns.compat.ysm.YsmCompat.clearExternalGunRender();
    }

    @SubscribeEvent
    public static void onRenderFramePre(RenderFrameEvent.Pre event) {
        // 定时器可能在本帧处理完主线程任务后才触发。
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.gameMode != null) {
            ShootKey.pollBurstFrame(mc);
            IClientPlayerGunOperator.fromLocalPlayer(mc.player).getDataHolder().pollPendingShot();
        }
        RefitTransform.tickInterpolation(event);
        TickAnimationEvent.tickAnimation(event);
        RenderCrosshairEvent.onRenderTick(event);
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

    // 1.2.0：键盘/鼠标边沿统一由 GunInputHandler 分发（每个边沿只触发一次），
    // 不再逐键位各挂一个监听。
    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        GunInputHandler.onKey(event);
    }

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Post event) {
        GunInputHandler.onMouseButtonPost(event);
    }

    @SubscribeEvent
    public static void onMousePre(InputEvent.MouseButton.Pre event) {
        GunInputHandler.onMouseButtonPre(event);
    }

    /** 1.2.0：展示柜/挂板选中格描边的提取阶段。 */
    @SubscribeEvent
    public static void onExtractBlockOutline(ExtractBlockOutlineRenderStateEvent event) {
        DisplayRackHighlight.onExtractBlockOutline(event);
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

    /**
     * 1.2.0：相机后坐、第一人称开火时间戳与准星散布包络都改挂击发后事件
     * （姊妹线在 TaCZFabricClient 里把原先的击发前监听换成了 GunFirePostEvent）。
     * 击发前事件不再做任何事：后事件只在真正击发后发布，无需再判 isCanceled。
     */
    @SubscribeEvent
    public static void onGunFirePost(GunFirePostEvent event) {
        CameraSetupEvent.initialCameraRecoilPost(event);
        FirstPersonRenderGunEvent.onGunFirePost(event);
        GunCrosshair.onLocalFire(event);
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
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        InventoryEvent.onPlayerLoggedOut(event);
        CommonNetworkCacheEvent.onClientPlayerLoggingOut(event);
        com.tacz.guns.compat.ysm.YsmCompat.clearExternalGunRender();
        // 1.2.0：断开即作废瞄具镜片资源（姊妹线 LOGGING_OUT 里的同一句）。
        com.tacz.guns.client.render.scope.ScopePipRenderer.invalidateLensResources();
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
    public static void onTooltip(ItemTooltipEvent event) {
        TooltipEvent.onTooltip(event.getItemStack(), event.getFlags(), event.getToolTip());
    }
}
