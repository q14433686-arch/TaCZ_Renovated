package com.tacz.guns.compat.iris;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.tacz.guns.GunMod;
import com.tacz.guns.init.CompatRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.HashSet;
import java.util.Set;

/** Optional Iris 1.11.x integration for the Minecraft 26.2 OpenGL renderer. Reflection-only. */
public final class IrisCompat {
    private static final Set<RenderPipeline> ASSIGNED_SCOPE_PIPELINES = new HashSet<>();
    private static boolean loggedScopePipelineFailure;
    /**
     * 帧内记忆值：{@code isUsingRenderPack()} 每帧会被问很多次，反射调用不便宜；
     * -1 表示「本帧还没算过」。由 {@link #beginFrame()} 在帧首清空。
     *
     * <p>注意<b>不能</b>对 {@link #isHandRendererActive()} 这么做 —— 那个值在一帧<b>内部</b>
     * 就会翻转（手部 pass 开始/结束），记住就错了。</p>
     */
    private static byte usingRenderPackThisFrame = -1;
    private static boolean loggedScopePipelineAssign;
    private static boolean handSolidResolved;
    private static Object handSolidInstance;
    private static java.lang.reflect.Method handIsRenderingSolidMethod;

    private IrisCompat() {
    }

    public static void initCompat() {
    }

    public static boolean isRenderShadow() {
        if (!ModList.get().isLoaded(CompatRegistry.IRIS)) {
            return false;
        }
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            return (Boolean) apiClass.getMethod("isRenderingShadowPass").invoke(api);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 每帧清一次帧内记忆值。挂在 {@code GameRenderer#extract} 的 HEAD。 */
    public static void beginFrame() {
        usingRenderPackThisFrame = -1;
        handSolidResolved = false;
    }

    public static boolean isUsingRenderPack() {
        if (usingRenderPackThisFrame >= 0) {
            return usingRenderPackThisFrame != 0;
        }
        boolean result = computeUsingRenderPack();
        usingRenderPackThisFrame = (byte) (result ? 1 : 0);
        return result;
    }

    private static boolean computeUsingRenderPack() {
        if (!ModList.get().isLoaded(CompatRegistry.IRIS)) {
            return false;
        }
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            return (Boolean) apiClass.getMethod("isShaderPackInUse").invoke(api);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * 当前是否在 Iris 手部 pass 的<b>实心</b>遍里。
     *
     * <p>Iris 一帧跑两遍手部 pass（solid → {@code gbuffers_hand}，translucent →
     * {@code gbuffers_hand_water}）。视模若被提交进两遍，动画状态机一帧推进两次，
     * 且两遍在 labPBR/SEUS 下照明不同，表现为枪身反射光源处整块明暗闪烁。</p>
     *
     * <p>解析不到 Iris 内部类时保守返回 {@code true}（当作实心遍）：宁可多画一遍，
     * 也不能因为反射失败把整把枪藏掉。</p>
     */
    public static boolean isHandRenderingSolid() {
        if (!handSolidResolved) {
            handSolidResolved = true;
            try {
                Class<?> handRenderer = Class.forName("net.irisshaders.iris.pathways.HandRenderer");
                handIsRenderingSolidMethod = handRenderer.getMethod("isRenderingSolid");
                java.lang.reflect.Field instance = handRenderer.getField("INSTANCE");
                handSolidInstance = instance.get(null);
            } catch (Throwable ignored) {
                handIsRenderingSolidMethod = null;
                handSolidInstance = null;
            }
        }
        if (handSolidInstance == null || handIsRenderingSolidMethod == null) {
            return true;
        }
        try {
            return (Boolean) handIsRenderingSolidMethod.invoke(handSolidInstance);
        } catch (Throwable ignored) {
            return true;
        }
    }

    /** 展示架轮廓（LINES program）指派；Iris 缺席或已分类时静默跳过。 */
    public static void assignRackOutlinePipeline(RenderPipeline pipeline) {
        if (!ModList.get().isLoaded(CompatRegistry.IRIS)) {
            return;
        }
        try {
            if (!assignPipelineToIris(pipeline, "LINES", "rack_outline") && !loggedScopePipelineAssign) {
                loggedScopePipelineAssign = true;
                GunMod.LOGGER.warn("[TACZ Iris] Cannot assign the rack outline pipeline to the LINES program.");
            }
        } catch (RuntimeException e) {
            if (!loggedScopePipelineAssign) {
                loggedScopePipelineAssign = true;
                GunMod.LOGGER.warn("[TACZ Iris] Cannot assign the rack outline pipeline.", e);
            }
        }
    }

    public static synchronized boolean assignPipelineToIris(RenderPipeline pipeline,
                                                            String irisProgramName,
                                                            String debugName) {
        if (!ModList.get().isLoaded(CompatRegistry.IRIS)) {
            return false;
        }
        if (ASSIGNED_SCOPE_PIPELINES.contains(pipeline)) {
            return true;
        }
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Class<?> programClass = Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            int minorRevision = (Integer) apiClass.getMethod("getMinorApiRevision").invoke(api);
            if (minorRevision < 3) {
                throw new IllegalStateException("Iris API revision " + minorRevision + " has no assignPipeline");
            }
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object irisProgram = Enum.valueOf((Class<? extends Enum>) programClass.asSubclass(Enum.class), irisProgramName);
            apiClass.getMethod("assignPipeline", RenderPipeline.class, programClass).invoke(api, pipeline, irisProgram);
            ASSIGNED_SCOPE_PIPELINES.add(pipeline);
            GunMod.LOGGER.info("[TACZ Iris] Assigned {} to the Iris {} program.", debugName, irisProgramName);
            return true;
        } catch (Throwable t) {
            // Iris 1.11.3+mc26.1.2 起会对常见 entity 管线做自动分类（日志
            // "Found fine program match ..."），此时重复 assign 会抛
            // IllegalStateException("Shader already assigned")。Iris 已分类 = 目的已达成，
            // 视为成功，不再告警（2026-08-21 LAN 实测日志，docs/records/SERVER_TEST_20260821_LAN.md）。
            Throwable cause = t;
            while (cause != null) {
                if (cause instanceof IllegalStateException
                        && cause.getMessage() != null
                        && cause.getMessage().startsWith("Shader already assigned")) {
                    ASSIGNED_SCOPE_PIPELINES.add(pipeline);
                    GunMod.LOGGER.info("[TACZ Iris] {} already classified by Iris ({}); keeping Iris assignment.",
                            debugName, cause.getMessage());
                    return true;
                }
                cause = cause.getCause();
            }
            if (!loggedScopePipelineFailure) {
                loggedScopePipelineFailure = true;
                GunMod.LOGGER.warn("[TACZ Iris] Iris cannot classify render pipeline {}; vanilla pipeline used.",
                        debugName, t);
            }
            return false;
        }
    }

    /** Assigns a custom mask-aware pipeline to Iris' first-person HAND program. */
    public static boolean assignScopePipelineToHand(RenderPipeline pipeline, String debugName) {
        return assignPipelineToIris(pipeline, "HAND", debugName);
    }

    /**
     * Iris on the OpenGL backend uses the optional uniform bridge. A Vulkan shader replacement
     * such as Sulkan has no verified equivalent API, so it takes the ordinary unmasked fallback.
     */
    public static boolean shouldDisableScopeMaskUnderShaderPack() {
        return ModList.get().isLoaded("sulkan");
    }

    public static boolean isHandRendererActive() {
        if (!ModList.get().isLoaded(CompatRegistry.IRIS) || !isUsingRenderPack()) {
            return false;
        }
        try {
            Class<?> handRendererClass = Class.forName("net.irisshaders.iris.pathways.HandRenderer");
            Object instance = handRendererClass.getField("INSTANCE").get(null);
            return (Boolean) handRendererClass.getMethod("isActive").invoke(instance);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Mirrors Iris' {@code MixinItemInHandRenderer#iris$skipTranslucentHands} phase gate.
     * When Iris is not in a shader-pack hand pass this returns true. During an Iris hand pass,
     * solid items render only in the solid phase; translucent items only in the translucent phase.
     */
    public static boolean shouldRenderInCurrentHandPhase(ItemStack stack) {
        if (!ModList.get().isLoaded(CompatRegistry.IRIS) || !isUsingRenderPack()) {
            return true;
        }
        try {
            Class<?> handRendererClass = Class.forName("net.irisshaders.iris.pathways.HandRenderer");
            Object instance = handRendererClass.getField("INSTANCE").get(null);
            boolean active = (Boolean) handRendererClass.getMethod("isActive").invoke(instance);
            if (!active) {
                return true;
            }
            boolean renderingSolid = (Boolean) handRendererClass.getMethod("isRenderingSolid").invoke(instance);
            boolean itemTranslucent = (Boolean) handRendererClass.getMethod("isHandTranslucent", ItemStack.class)
                    .invoke(instance, stack);
            return renderingSolid != itemTranslucent;
        } catch (Throwable ignored) {
            return true;
        }
    }

    @Deprecated
    public static boolean endBatch(Object bufferSource) {
        return false;
    }

    public static boolean endBatch(SubmitNodeCollector collector) {
        return false;
    }
    public static boolean hasActiveIrisPack() {
        return ModList.get().isLoaded(CompatRegistry.IRIS) && isUsingRenderPack();
    }
    public static void assignEmissivePipeline(RenderPipeline pipeline) {
        tryAssignPipeline(pipeline, "EMISSIVE_ENTITIES");
    }
    public static void assignEntityPipeline(RenderPipeline pipeline, boolean hand, boolean emissive) {
        tryAssignPipeline(pipeline, hand ? "HAND" : emissive ? "EMISSIVE_ENTITIES" : "ENTITIES");
    }
    private static void tryAssignPipeline(RenderPipeline pipeline, String program) {
        if (!ModList.get().isLoaded(CompatRegistry.IRIS)) return;
        try {
            if (!assignProgram(pipeline, program)) GunMod.LOGGER.warn("Iris cannot assign {} to {}", pipeline.getLocation(), program);
        } catch (ReflectiveOperationException | RuntimeException e) {
            GunMod.LOGGER.warn("Cannot assign {} to Iris {}", pipeline.getLocation(), program, e);
        }
    }

    private static boolean assignProgram(RenderPipeline pipeline, String program) throws ReflectiveOperationException {
        Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
        Object instance = api.getMethod("getInstance").invoke(null);
        if ((Integer) api.getMethod("getMinorApiRevision").invoke(instance) < 3) return false;
        Class<?> programs = Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
        @SuppressWarnings({"unchecked", "rawtypes"})
        Object selected = Enum.valueOf((Class<? extends Enum>) programs.asSubclass(Enum.class), program);
        api.getMethod("assignPipeline", RenderPipeline.class, programs).invoke(instance, pipeline, selected);
        return true;
    }
}
