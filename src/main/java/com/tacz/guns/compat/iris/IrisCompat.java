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

    public static boolean isUsingRenderPack() {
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
     * 【26.3 移植】只认 Iris 本身的光影包状态，不走「有 shader mod 就当启用」的通用回退。
     * 与 {@link #isUsingRenderPack()} 的差别只在 Sulkan：某些材质（自发光/闪光）宁可退回原版
     * 也不要套 Iris 专用管线。
     */
    public static boolean hasActiveIrisPack() {
        return ModList.get().isLoaded(CompatRegistry.IRIS) && isUsingRenderPack();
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

    /** Custom entity-vertex materials (particles and illuminated bones). Do not count these
     * registrations towards optical mask readiness or reassign any vanilla pipeline.
     * 【26.3 移植】与 assignPipelineToIris 同一套反射，但失败只记一条 warning。 */
    public static void assignEntityPipeline(RenderPipeline pipeline, boolean hand, boolean emissive) {
        tryAssignPipeline(pipeline, hand ? "HAND" : emissive ? "EMISSIVE_ENTITIES" : "ENTITIES");
    }

    /** Self-emitting colours use the pack's emissive program in either view. HAND is normally lit. */
    public static void assignEmissivePipeline(RenderPipeline pipeline) {
        tryAssignPipeline(pipeline, "EMISSIVE_ENTITIES");
    }

    public static void assignRackOutlinePipeline(RenderPipeline pipeline) {
        tryAssignPipeline(pipeline, "LINES");
    }

    private static void tryAssignPipeline(RenderPipeline pipeline, String program) {
        if (!ModList.get().isLoaded(CompatRegistry.IRIS)) return;
        try {
            if (!assignProgram(pipeline, program)) {
                GunMod.LOGGER.warn("Iris cannot assign {} to {}", pipeline.getLocation(), program);
            }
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
}
