package com.tacz.guns.mixin.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.blaze3d.vertex.PoseStack;
import cn.sh1rocu.tacz.compat.meshloader.render.PolyMeshGpuRenderer;
import com.tacz.guns.api.client.event.RenderItemInHandBobEvent;
import com.tacz.guns.api.client.event.RenderLevelBobEvent;
import com.tacz.guns.client.render.scope.ScopeMaskRenderer;
import com.tacz.guns.client.render.scope.ScopePipRenderer;
import com.tacz.guns.client.render.scope.ScopePipelinePrewarm;
import com.tacz.guns.client.render.scope.ScopeFinalOverlayState;
import com.tacz.guns.client.render.scope.ScopePipResourceProbe;
import com.tacz.guns.client.render.scope.ScopePipTrace;
import com.tacz.guns.client.renderer.other.GunHurtBobTweak;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.compat.shader.ShaderCompat;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 26.2 bob hooks. RenderFrameEvent is already fired by NeoForge ClientHooks. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    /**
     * 二次渲染那一遍要用的三样东西，全部取自 GameRenderer 自己的字段。
     *
     * <p>不用 {@code @Inject(locals = ...)} 捕获 {@code renderLevel} 的局部变量：
     * 局部变量表随编译器与版本漂移，捕获式注入极脆。而这三个字段正是 vanilla 传给
     * {@code LevelRenderer#render} 的那几个实参的来源。</p>
     */
    @Shadow
    @Final
    private CrossFrameResourcePool resourcePool;
    @Shadow
    @Final
    private FogRenderer fogRenderer;
    @Shadow
    @Final
    private GameRenderState gameRenderState;

    @Unique
    private boolean tacz$renderingItemInHand;

    @Inject(method = "renderItemInHand", at = @At("HEAD"))
    private void tacz$beginHandPass(CallbackInfo ci) {
        // 26.3: renderItemInHand 的形参由 (CameraRenderState, float, Matrix4fc)
        // 变为 (CameraRenderState, PlayerRenderState, GpuTextureView)。本注入只要
        // 「进/出手部 pass」这个时机，一个参数都不读 —— 采用 mixin 的空形参形式
        // （只声明 CallbackInfo），对目标签名漂移免疫（refab 26.3 同款）。
        this.tacz$renderingItemInHand = true;
        ScopeMaskRenderer.setInHandPass(true);
    }

    @Inject(method = "renderItemInHand", at = @At("RETURN"))
    private void tacz$endHandPass(CallbackInfo ci) {
        // 【26.3】第一人称 poly_mesh 的 GPU 绘制【不在这里】：RETURN 处
        // modelViewStack 已 popMatrix（MV_draw 丢失 ⇒ 无光影「只有正北跟手」），
        // 且 Iris 下手部早已在 LevelRenderer.render 内由 HandRenderer 画完，
        // 拖到这里消费会用 vanilla stride 解读 Iris 宽格式 VBO（光影下「拉伸成片」）。
        // 消费点现位于 FeatureRenderDispatcherMixin（renderAllFeatures 内 executeSolid
        // 之后，复用传入的 pass）。
        this.tacz$renderingItemInHand = false;
        ScopeMaskRenderer.setInHandPass(false);
    }

    @Unique
    private boolean tacz$isItemInHandBobPass() {
        return this.tacz$renderingItemInHand || ShaderCompat.isHandRendererActive();
    }

    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void tacz$bobHurt(CameraRenderState cameraState, PoseStack poseStack, CallbackInfo ci) {
        if (minecraft.getCameraEntity() instanceof LocalPlayer player && !player.isDeadOrDying()) {
            float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            if (GunHurtBobTweak.onHurtBobTweak(player, poseStack, partialTick)) {
                ci.cancel();
                return;
            }
        }

        if (this.tacz$isItemInHandBobPass()) {
            RenderItemInHandBobEvent.BobHurt event = new RenderItemInHandBobEvent.BobHurt();
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) {
                ci.cancel();
            }
        } else {
            RenderLevelBobEvent.BobHurt event = new RenderLevelBobEvent.BobHurt();
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) {
                ci.cancel();
            }
        }
    }

    // Keep the death roll and direction rotations vanilla. Only scale the hurt-tilt rotation.
    @org.spongepowered.asm.mixin.injection.ModifyArg(method = "bobHurt", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V", ordinal = 2), index = 1)
    private float tacz$heldGunHurtTilt(float angle) {
        if (minecraft.options.getCameraType().isFirstPerson()
                && minecraft.getCameraEntity() instanceof LocalPlayer player && !player.isDeadOrDying()
                && player.getMainHandItem().getItem() instanceof com.tacz.guns.api.item.gun.AbstractGunItem) {
            return GunHurtBobTweak.heldGunTilt(angle, player.getHurtDir(), com.tacz.guns.config.client.RenderConfig.GUN_HURT_BOB_MULTIPLIER.get());
        }
        return angle;
    }

    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void tacz$bobView(CameraRenderState cameraState, PoseStack poseStack, CallbackInfo ci) {
        if (this.tacz$isItemInHandBobPass()) {
            RenderItemInHandBobEvent.BobView event = new RenderItemInHandBobEvent.BobView();
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) {
                ci.cancel();
            }
        } else {
            RenderLevelBobEvent.BobView event = new RenderLevelBobEvent.BobView();
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) {
                ci.cancel();
            }
        }
    }

    // ------------------------------------------------------------------
    // 镜内画中画（ScopePipRenderer）的三个时机
    // ------------------------------------------------------------------

    /**
     * 【重投影模式】世界画完、视模开画之前，把主画面拷一份。
     *
     * <p>再早世界还没画完；再晚拷贝里会混进枪和手，镜片里就会出现一把缩小的枪。
     *
     * <p>光影下这个注入点的含义不同：Iris 把手部渲染搬进了
     * {@code LevelRenderer#render} 内部，于是此刻整条 Iris 管线已经收工，
     * 主 target 里是最终画面 —— 合成直接在它上面做（下一句）。
     */
    @Inject(
            method = "renderLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V",
                    shift = At.Shift.AFTER
            )
    )
    private void tacz$captureSceneForScopePip(CallbackInfo ci) {
        ScopePipTrace.mark("VANILLA LevelRenderer#render END (anything after this draws over the finished world)");
        ScopePipRenderer.captureScene(this.minecraft);
        // 【光影路径】无光影时这一句立即返回（合成仍在阶段边界完成，
        // 那里才能让准星盖在 PIP 之上）。
        ScopePipRenderer.compositeAfterLevelUnderShaders();
        // 【光影后置覆盖】光影下上面那次合成画在手持【之后】
        // （Iris 把整个手部 pass 搬进了 LevelRenderer#render），会把刚画好的
        // 物理目镜框整片盖掉 —— 孔径里那一圈变成放大的世界，对着光就是
        // 「遮光环半透明」。1.2.0 的 ScopeFinalOverlayState 在这里把帧内排队的
        // 目镜框 / 准星 / 文字快照重画到合成之上。无排队时立即返回。
        ScopeFinalOverlayState.renderAfterLevelComposite();
    }

    /**
     * 【二次渲染模式】用窄 FOV 把世界再画一遍，插在 vanilla 主世界渲染<b>之前</b>。
     *
     * <p>与上面的拷贝注入点刻意<b>相反</b>（BEFORE 而不是 AFTER），因为两种模式的约束相反：
     * 拷贝要 AFTER（世界得先画完）；二次渲染要 BEFORE（让 vanilla 那一遍收尾，
     * 把我们可能污染到的共享状态覆盖回去）。
     *
     * <p>注入点选 {@code INVOKE + BEFORE} 而不是方法 HEAD：投影矩阵与雾缓冲都在那之后、
     * 这次调用之前才准备好，而我们两样都要用。</p>
     */
    @Inject(
            method = "renderLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V",
                    shift = At.Shift.BEFORE
            )
    )
    private void tacz$renderScopePipView(CallbackInfo ci) {
        // 26.3: renderLevel() 不再带 DeltaTracker 形参，镜内那一遍需要的 partialTick
        // 改向 Minecraft 的 DeltaTracker 现取 —— 同一帧内同一个对象，取值与旧形参逐位相同。
        ScopePipRenderer.renderScopeView(this.minecraft, this.resourcePool,
                this.fogRenderer, this.gameRenderState, this.minecraft.getDeltaTracker());
        // 紧接着就是 vanilla 那一遍。有了这个界标，日志里「谁在什么阶段解析了哪个 target」
        // 就能一眼分段。
        ScopePipTrace.mark("VANILLA LevelRenderer#render BEGIN (its clear pass wipes the main target)");
    }

    /**
     * 【二次渲染模式 · 输出重定向】那一遍期间，把主 target 换成离屏 target。
     *
     * <p>刻意注入<b>方法</b>而不是用 {@code @Accessor} 改 {@code private final mainRenderTarget}
     * 字段：final 字段可能被 JIT 常量折叠，也容易被别处缓存住引用，
     * 而所有调用方取 target 走的都是这个 public 方法。</p>
     *
     * <p>{@link ScopePipRenderer#redirectTarget()} 只在那一次调用的 try/finally 窗口内
     * 返回非 null，其余任何时候都返回 null，所以对不用二次渲染的玩家就是一次 null 判断。</p>
     */
    @Inject(method = "mainRenderTarget", at = @At("HEAD"), cancellable = true)
    private void tacz$redirectMainRenderTarget(CallbackInfoReturnable<RenderTarget> cir) {
        RenderTarget scopeTarget = ScopePipRenderer.redirectTarget();
        // 【诊断】这里是所有渲染目标解析的必经之路 —— 打开 ScopePipDebugTrace
        // 就能看清「镜内那一遍期间谁还在解析真正的主 target」。
        if (ScopePipTrace.enabled()) {
            ScopePipTrace.targetResolved(scopeTarget, scopeTarget != null);
        }
        if (scopeTarget != null) {
            cir.setReturnValue(scopeTarget);
        }
    }

    /**
     * 每帧唯一的「瞄具帧状态归零」点。
     *
     * <p>接在 {@code extract} 的 HEAD 上，因为 {@code Minecraft#runTick} 的顺序是
     * <b>extract → render</b> —— 这是本帧最早、且一定会执行到的位置，于是本帧所有
     * 消费者（extract 里的 FOV 事件、renderLevel 里的镜内抓取、手部 pass 里的合成）
     * 看到的都是同一份定义明确的状态。</p>
     *
     * <p>绝不能放在手部 pass 里：Iris 的 {@code HandRenderer} 一帧调用两次
     * {@code renderAllFeatures}，第二次会把第一次的结果抹掉。</p>
     */
    @Inject(method = "extract", at = @At("HEAD"))
    private void tacz$beginScopeFrame(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        IrisCompat.beginFrame();
        ScopeMaskRenderer.beginFrame();
        ScopePipRenderer.beginFrame();
        // 1.2.0 诊断探针（默认关闭）的帧计数。
        ScopePipResourceProbe.beginFrame();
        // poly_mesh GPU 绘制表：与掩码同点归零，一帧内单调累积、手部 pass 消费。
        PolyMeshGpuRenderer.beginFrame();
        // Try to register known HAND assignments before this frame's world
        // rendering and the PIP prewarm immediately below.
        if (minecraft.level != null) ScopePipelinePrewarm.prepareIrisHandAssignments();
        // Existing PIP prewarm precedes world rendering on the audited normal
        // frame path. This ordering alone does not prove GPU/context safety for
        // every loader, backend or third-party nested render path.
        ScopePipRenderer.prewarmShaderPipelineIfNeeded();
        ScopePipTrace.beginFrame();
    }
}
