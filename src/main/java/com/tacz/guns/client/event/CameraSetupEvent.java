package com.tacz.guns.client.event;

import com.tacz.guns.util.time.ClientGunTime;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.event.BeforeRenderHandEvent;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.client.other.KeepingItemRenderer;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.nbt.AttachmentItemDataAccessor;
import com.tacz.guns.api.modifier.ParameterizedCachePair;
import com.tacz.guns.client.renderer.item.AnimateGeoItemRenderer;
import com.tacz.guns.client.render.scope.ScopePipRenderState;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.client.resource.pojo.display.gun.AdsFov;
import com.tacz.guns.client.resource.index.ClientGunIndex;
import com.tacz.guns.config.client.RenderConfig;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.modifier.custom.RecoilModifier;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.util.math.MathUtil;
import com.tacz.guns.util.math.Easing;
import com.tacz.guns.util.math.SecondOrderDynamics;
import com.tacz.guns.client.renderer.item.BuiltinItemRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.math3.analysis.polynomials.PolynomialSplineFunction;

import java.util.Optional;

public class CameraSetupEvent {
    /**
     * 用于平滑 FOV 变化
     */
    public static final SecondOrderDynamics WORLD_FOV_DYNAMICS = new SecondOrderDynamics(0.5f, 1.2f, 0.5f, 0);
    public static final SecondOrderDynamics ITEM_MODEL_FOV_DYNAMICS = new SecondOrderDynamics(0.5f, 1.2f, 0.5f, 0);
    private static PolynomialSplineFunction pitchSplineFunction;
    private static PolynomialSplineFunction yawSplineFunction;
    private static long shootTimeStamp = -1L;
    private static double xRotO = 0;
    private static double yRotO = 0;
    private static final ThreadLocal<FovPass> ACTIVE_FOV_PASS = new ThreadLocal<>();

    private enum FovPass {
        WORLD,
        ITEM
    }

    /**
     * NeoForge 26.2 removed {@code ComputeFov#usedConfiguredFov()}, although the event is still
     * posted from the helper shared by Camera's world and HUD/item FOV calculations. CameraMixin
     * brackets those two callers so this listener can preserve their distinct behavior.
     */
    public static void beginWorldFovPass() {
        ACTIVE_FOV_PASS.set(FovPass.WORLD);
    }

    public static void beginItemFovPass() {
        ACTIVE_FOV_PASS.set(FovPass.ITEM);
    }

    public static void endFovPass() {
        ACTIVE_FOV_PASS.remove();
    }

    public static void applyLevelCameraAnimation(ViewportEvent.ComputeCameraAngles event) {
        if (!Minecraft.getInstance().options.bobView().get()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ItemStack stack = KeepingItemRenderer.getRenderer().getCurrentItem();
        // 尝试调用物品的自定义相机动画
        if (BuiltinItemRendererRegistry.INSTANCE.get(stack.getItem()) instanceof AnimateGeoItemRenderer<?, ?> renderer) {
            renderer.applyLevelCameraAnimation(event, stack, player);
        }

    }

    public static void applyItemInHandCameraAnimation(BeforeRenderHandEvent event) {
        if (!Minecraft.getInstance().options.bobView().get()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ItemStack stack = KeepingItemRenderer.getRenderer().getCurrentItem();
        // 尝试调用物品的自定义相机动画
        if (BuiltinItemRendererRegistry.INSTANCE.get(stack.getItem()) instanceof AnimateGeoItemRenderer<?, ?> renderer) {
            renderer.applyItemInHandCameraAnimation(event, stack, player);
        }
    }

    public static void applyScopeMagnification(ViewportEvent.ComputeFov event) {
        if (ACTIVE_FOV_PASS.get() != FovPass.WORLD) {
            return; // 只修改世界渲染的 fov，因此如果是手部渲染 fov 事件，则返回
        }
        Entity entity = event.getCamera().entity();
        if (entity instanceof LivingEntity livingEntity) {
            ItemStack stack = KeepingItemRenderer.getRenderer().getCurrentItem();
            if (!(stack.getItem() instanceof IGun iGun)) {
                float fov = WORLD_FOV_DYNAMICS.update((float) event.getFOV());
                event.setFOV(fov);
                return;
            }
            // 【镜内画中画】开着 PIP 时，倍镜的放大由镜内那一遍负责，
            // 世界 FOV 必须原样不动 —— 否则镜外也跟着被拉近，两处放大叠在一起。
            //
            // 判据刻意【不看开镜进度】：抬镜途中若判据翻转，世界 FOV 会毫无理由地跳一下。
            //
            // 每帧重新问一次、不缓存：PIP 若在运行期出错自我停用，
            // 下一帧整屏变焦就自动接管，不会留下「既没 PIP 也没放大」的死角。
            if (ScopePipRenderState.suppressesWorldFovZoom((float) event.getPartialTick())) {
                float aimingProgressPip;
                if (livingEntity instanceof LocalPlayer localPlayerPip) {
                    aimingProgressPip = IClientPlayerGunOperator.fromLocalPlayer(localPlayerPip).getClientAimingProgress((float) event.getPartialTick());
                } else {
                    aimingProgressPip = IGunOperator.fromLivingEntity(livingEntity).getSynAimingProgress();
                }
                float worldZoom = ScopePipRenderState.worldZoomAtProgress(aimingProgressPip);
                float fov = WORLD_FOV_DYNAMICS.update(worldZoom > 1.0f
                        ? (float) MathUtil.magnificationToFov(worldZoom, event.getFOV())
                        : (float) event.getFOV());
                event.setFOV(fov);
                return;
            }
            float zoom = iGun.getAimingZoom(stack);
            AdsFov.Channel curve = TimelessAPI.getGunDisplay(stack).map(GunDisplayInstance::getAdsFov).map(AdsFov::getWorld).orElse(null);
            float progress = fovProgress(livingEntity, (float) event.getPartialTick(), curve);
            float target = (float) MathUtil.magnificationToFov(1 + (zoom - 1) * progress, event.getFOV());
            event.setFOV(applyFovCurve(WORLD_FOV_DYNAMICS, target, curve));
        }
    }

    public static void applyGunModelFovModifying(ViewportEvent.ComputeFov event) {
        if (ACTIVE_FOV_PASS.get() != FovPass.ITEM) {
            return; // 只修改手部物品的 fov，因此如果是世界渲染 fov 事件，则返回
        }
        Entity entity = event.getCamera().entity();
        if (entity instanceof LivingEntity livingEntity) {
            ItemStack stack = KeepingItemRenderer.getRenderer().getCurrentItem();
            if (!(stack.getItem() instanceof IGun iGun)) {
                float fov = ITEM_MODEL_FOV_DYNAMICS.update((float) event.getFOV());
                event.setFOV(fov);
                return;
            }
            Identifier scopeItemId = iGun.getAttachmentId(stack, AttachmentType.SCOPE);
            if (scopeItemId.equals(DefaultAssets.EMPTY_ATTACHMENT_ID)) {
                scopeItemId = iGun.getBuiltInAttachmentId(stack, AttachmentType.SCOPE);
            }
            CompoundTag scopeTag = iGun.getAttachmentTag(stack, AttachmentType.SCOPE);
            int zoomNumber = AttachmentItemDataAccessor.getZoomNumberFromTag(scopeTag);
            var display = TimelessAPI.getGunDisplay(stack);
            float base = display.map(GunDisplayInstance::getModelFov).orElse((float) event.getFOV());
            Identifier resolved = scopeItemId;
            var fovs = TimelessAPI.getClientAttachmentVariantIndex(resolved, scopeTag).map(index -> index.getViewsFov())
                    .or(() -> TimelessAPI.getClientAttachmentIndex(resolved).map(index -> index.getViewsFov()));
            float modified = fovs.map(fov -> fov[Math.floorMod(zoomNumber, fov.length)])
                    .orElseGet(() -> display.map(GunDisplayInstance::getZoomModelFov).orElse(base));
            AdsFov.Channel curve = display.map(GunDisplayInstance::getAdsFov).map(AdsFov::getModel).orElse(null);
            float progress = fovProgress(livingEntity, (float) event.getPartialTick(), curve);
            event.setFOV(applyFovCurve(ITEM_MODEL_FOV_DYNAMICS, Mth.lerp(progress, base, modified), curve));
        }
    }

    private static float fovProgress(LivingEntity entity, float partialTick, AdsFov.Channel curve) {
        float progress = entity instanceof LocalPlayer player
                ? IClientPlayerGunOperator.fromLocalPlayer(player).getClientAimingProgress(partialTick)
                : IGunOperator.fromLivingEntity(entity).getSynAimingProgress();
        return curve == null ? (float) Easing.easeInExpo(progress) : curve.evaluate(progress);
    }

    private static float applyFovCurve(SecondOrderDynamics smoother, float target, AdsFov.Channel curve) {
        // Even in direct mode advance the smoother so switching guns doesn't restore a stale FOV.
        float smoothed = smoother.update(target);
        return curve == null || curve.isSmooth() ? smoothed : target;
    }

    // Kept callable for integrations. Our own listener only runs after all pre callbacks voted.
    public static void initialCameraRecoil(GunFireEvent event) {
        if (!event.isCanceled() && event.getLogicalSide().isClient()) initialCameraRecoil(event.getShooter());
    }

    public static void initialCameraRecoilPost(GunFirePostEvent event) {
        if (event.getLogicalSide().isClient()) initialCameraRecoil(event.getShooter());
    }

    private static void initialCameraRecoil(LivingEntity shooter) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (!shooter.equals(player)) {
                return;
            }
            ItemStack mainHandItem = player.getMainHandItem();
            if (!(mainHandItem.getItem() instanceof IGun iGun)) {
                return;
            }
            AttachmentCacheProperty cacheProperty = IGunOperator.fromLivingEntity(player).getCacheProperty();
            if (cacheProperty == null) {
                return;
            }
            Identifier gunId = iGun.getGunId(mainHandItem);
            Optional<ClientGunIndex> gunIndexOptional = TimelessAPI.getClientGunIndex(gunId);
            if (gunIndexOptional.isEmpty()) {
                return;
            }
            ClientGunIndex gunIndex = gunIndexOptional.get();
            GunData gunData = gunIndex.getGunData();
            // 获取所有配件对摄像机后坐力的修改
            ParameterizedCachePair<Float, Float> attachmentRecoilModifier = cacheProperty.getCache(RecoilModifier.ID);
            IClientPlayerGunOperator clientPlayerGunOperator = IClientPlayerGunOperator.fromLocalPlayer(player);
            float partialTicks = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
            float aimingProgress = clientPlayerGunOperator.getClientAimingProgress(partialTicks);
            float zoom = iGun.getAimingZoom(mainHandItem);
            float aimingRecoilModifier = 1 - aimingProgress + aimingProgress / (float) Math.min(Math.sqrt(zoom), 1.5);
            // 如果是趴下，那么后坐力按 data 设计减少（默认为降低一半）
            if (!player.isSwimming() && player.getPose() == Pose.SWIMMING) {
                aimingRecoilModifier = aimingRecoilModifier * gunData.getCrawlRecoilMultiplier();
            }
            pitchSplineFunction = gunData.getRecoil().genPitchSplineFunction((float) attachmentRecoilModifier.left().eval(aimingRecoilModifier));
            yawSplineFunction = gunData.getRecoil().genYawSplineFunction((float) attachmentRecoilModifier.right().eval(aimingRecoilModifier));
            shootTimeStamp = ClientGunTime.nowMillis();
            xRotO = 0;
            yRotO = 0;
    }

    public static void applyCameraRecoil(ViewportEvent.ComputeCameraAngles event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        long timeTotal = ClientGunTime.nowMillis() - shootTimeStamp;
        if (pitchSplineFunction != null && pitchSplineFunction.isValidPoint(timeTotal)) {
            double value = pitchSplineFunction.value(timeTotal);
            player.setXRot(player.getXRot() - (float) (value - xRotO));
            xRotO = value;
        }
        if (yawSplineFunction != null && yawSplineFunction.isValidPoint(timeTotal)) {
            double value = yawSplineFunction.value(timeTotal);
            player.setYRot(player.getYRot() - (float) (value - yRotO));
            yRotO = value;
        }
    }

    public static void resetTimestamp() {
        shootTimeStamp = -1;
        pitchSplineFunction = null;
        yawSplineFunction = null;
        xRotO = 0;
        yRotO = 0;
    }

    public static void onComputeMovementFov(ComputeFovModifierEvent event) {
        if (!RenderConfig.DISABLE_MOVEMENT_ATTRIBUTE_FOV.get()) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        float f = 1.0f;
        if (player.getMainHandItem().getItem() instanceof AbstractGunItem) {
            if (player.getAbilities().flying) {
                f *= 1.1F;
            }
            event.setNewFovModifier(player.isSprinting() ? 1.15f * f : f);
        }
    }
}
