package com.tacz.guns.client.render.scope;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.tacz.guns.GunMod;
import com.tacz.guns.client.model.bedrock.IlluminatedMaterials;
import com.tacz.guns.client.particle.bedrock.particle.world.SnowstormMaterials;
import com.tacz.guns.compat.iris.IrisHandAssignmentWarmup;
import com.tacz.guns.init.CompatRegistry;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Best-effort vanilla scope pipeline cache warming and early Iris HAND assignment.
 *
 * <p>A 2026-09-20 crash log motivated the existing vanilla cache warmup, but the
 * fixed Iris 1.12 source checks for a nullable/non-frontend pipeline before its
 * override. That old log does not prove a null dereference in this Iris version.
 * {@link #touch(RenderPipeline)} uses Iris' optional bypass and only touches the
 * vanilla cache: it does not prove the Iris shader variant or GPU pipeline was
 * prepared. Reloads, compilation failures and other Iris versions still need
 * runtime verification.</p>
 *
 * <p>The separate frame-head registration below attempts to make known finite
 * HAND mappings available before Iris enumerates them on the normal frame path.
 * Registration success likewise does not establish that Iris or the driver
 * successfully compiled every variant.</p>
 */
public final class ScopePipelinePrewarm {

    /** 上次快照与本次不同的逐管线状态：OK / PENDING（miss，编译中）/ FAILED（抛异常）。 */
    private static final Map<RenderPipeline, String> LAST_STATE = new LinkedHashMap<>();
    /** 失败退避：同一条管线失败后隔 200 tick 再试（防止每 tick 重编刷屏+卡帧）。 */
    private static final Map<RenderPipeline, Long> FAILED_BACKOFF = new LinkedHashMap<>();
    private static long tickCount = 0;

    private static boolean bypassFieldChecked = false;
    @Nullable
    private static Field bypassField;
    private static final IrisHandAssignmentWarmup IRIS_HAND_ASSIGNMENTS = new IrisHandAssignmentWarmup();
    // Material factories also call touch(). Early registration runs during extract,
    // so queue those compile requests for the existing client-tick warmup instead.
    // Identity deduplicates the same pipeline without conflating distinct objects.
    private static final Set<RenderPipeline> DEFERRED_TOUCHES = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final ThreadLocal<Boolean> DEFER_TOUCHES = new ThreadLocal<>();
    private static boolean loggedIrisAssignmentWarmupFailure;
    private static final BooleanSupplier REGISTER_IRIS_HAND_PIPELINES = () -> IrisHandAssignmentWarmup.runIndependent(
            // Try the other material groups even if one reports failure or throws.
            // Each successful assignment is idempotent on a later retry.
            ScopeBodyRenderTypes::prepareIrisHandPipelines,
            ScopeTextRenderTypes::prepareIrisHandPipelines,
            IlluminatedMaterials::prepareIrisHandPipelines,
            SnowstormMaterials::prepareIrisHandPipelines);

    private ScopePipelinePrewarm() {
    }

    /**
     * Register the finite HAND mappings before Iris constructs/prepares its world
     * pipeline. Called on the client frame thread at extract HEAD, not in a pass.
     * A failed attempt is logged once and retried with bounded backoff. Touches
     * initiated by the factories on this thread are deferred to client tick;
     * this does not prove that a driver or an Iris mixin accepted the prewarm.
     */
    public static void prepareIrisHandAssignments() {
        if (IRIS_HAND_ASSIGNMENTS.isComplete() || !ModList.get().isLoaded(CompatRegistry.IRIS)) return;
        Boolean previousDeferral = DEFER_TOUCHES.get();
        DEFER_TOUCHES.set(true);
        try {
            if (IRIS_HAND_ASSIGNMENTS.run(true, REGISTER_IRIS_HAND_PIPELINES)) {
                if (loggedIrisAssignmentWarmupFailure) {
                    GunMod.LOGGER.info("[TACZ Iris] Early HAND pipeline registration recovered; GPU preparation remains unverified.");
                }
            } else if (!loggedIrisAssignmentWarmupFailure) {
                loggedIrisAssignmentWarmupFailure = true;
                GunMod.LOGGER.warn("[TACZ Iris] Some early HAND pipeline assignments failed; they will be retried.");
            }
        } catch (RuntimeException | LinkageError failure) {
            if (!loggedIrisAssignmentWarmupFailure) {
                loggedIrisAssignmentWarmupFailure = true;
                GunMod.LOGGER.warn("[TACZ Iris] Early HAND pipeline registration failed; it will be retried.", failure);
            }
        } finally {
            if (previousDeferral == null) DEFER_TOUCHES.remove();
            else DEFER_TOUCHES.set(previousDeferral);
        }
    }

    /**
     * 客户端 tick 入口（{@code ClientGameEvents} 注册在 NeoForge {@code ClientTickEvent.Post}）。
     */
    public static void tick(@Nullable Minecraft mc) {
        if (mc == null || mc.level == null) {
            return;
        }
        tickCount++;
        ArrayList<RenderPipeline> deferred;
        synchronized (DEFERRED_TOUCHES) {
            deferred = new ArrayList<>(DEFERRED_TOUCHES);
            DEFERRED_TOUCHES.clear();
        }
        deferred.forEach(ScopePipelinePrewarm::touch);
        ScopeBodyRenderTypes.prewarmCompiledPipelines();
        ScopeTextRenderTypes.prewarmCompiledPipelines();
        ScopeMaskRenderer.prewarmCompiledPipelines();
        ScopePipRenderer.prewarmCompiledPipelines();
        cn.sh1rocu.tacz.compat.meshloader.render.PolyMeshGpuRenderer.prewarmCompiledPipelines();
        logStateChangeIfAny();
    }

    /**
     * 编译（或确认已编译）单条管线。由各持管线的类在自己的
     * {@code prewarmCompiledPipelines()} 里逐条调用。
     */
    public static void touch(@Nullable RenderPipeline pipeline) {
        if (pipeline == null) {
            return;
        }
        if (Boolean.TRUE.equals(DEFER_TOUCHES.get())) {
            synchronized (DEFERRED_TOUCHES) {
                DEFERRED_TOUCHES.add(pipeline);
            }
            return;
        }
        Long backoffUntil = FAILED_BACKOFF.get(pipeline);
        if (backoffUntil != null && tickCount < backoffUntil) {
            return;
        }
        boolean bypassToggled = enterIrisBypass();
        try {
            // 26.3 直接调用 RenderSystem.getCompiledPipeline；26.2 没有该方法 ——
            // 反射探测：测试替身实现它并记录编译请求（COMPILED 断言依赖此副作用）；
            // 真实 26.2 无此方法 → NoSuchMethodException → 视为已由注册期编译。
            Object compiled;
            try {
                var method = RenderSystem.class.getMethod("getCompiledPipeline", RenderPipeline.class);
                compiled = method.invoke(null, pipeline);
            } catch (NoSuchMethodException absentOn262) {
                compiled = pipeline;
            }
            setState(pipeline, compiled != null ? "OK" : "PENDING");
        } catch (Throwable t) {
            // 编译硬失败（比如着色器源缺失 —— 崩溃日志里见过的
            // "Couldn't find source for VERTEX shader" 一族）。
            // 交给退避机制，不打断其他管线。
            FAILED_BACKOFF.put(pipeline, tickCount + 200L);
            setState(pipeline, "FAILED (" + t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage()).lines().findFirst().orElse("") + ")");
        } finally {
            exitIrisBypass(bypassToggled);
        }
    }

    private static void setState(RenderPipeline pipeline, String state) {
        LAST_STATE.put(pipeline, state);
    }

    /**
     * 只在「快照变化」时打一行小结 —— 常态全 OK 不打；有管线从 OK 变成
     * PENDING/FAILED（资源重载抖掉缓存）或恢复时各打一行。
     */
    private static void logStateChangeIfAny() {
        if (LAST_STATE.isEmpty()) {
            return;
        }
        StringBuilder bad = new StringBuilder();
        int ok = 0;
        for (Map.Entry<RenderPipeline, String> e : LAST_STATE.entrySet()) {
            String state = e.getValue();
            if ("OK".equals(state)) {
                ok++;
            } else {
                if (bad.length() > 0) {
                    bad.append("; ");
                }
                bad.append(e.getKey().getLocation()).append(" -> ").append(state);
            }
        }
        String signature = ok + "|" + bad;
        if (!signature.equals(lastSignature)) {
            lastSignature = signature;
            if (bad.isEmpty()) {
                GunMod.LOGGER.info("[TACZ Scope] Pipeline prewarm: {} custom pipelines available in the vanilla cache.", ok);
            } else {
                GunMod.LOGGER.warn("[TACZ Scope] Pipeline prewarm: {} ok, outstanding: {}", ok, bad);
            }
        }
    }

    private static String lastSignature = null;

    static boolean enterIrisBypass() {
        Field f = bypassField();
        if (f == null) {
            return false;
        }
        try {
            if (!f.getBoolean(null)) {
                f.setBoolean(null, true);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    static void exitIrisBypass(boolean toggled) {
        if (!toggled) {
            return;
        }
        Field f = bypassField();
        if (f == null) {
            return;
        }
        try {
            f.setBoolean(null, false);
        } catch (Throwable ignored) {
        }
    }

    @Nullable
    private static Field bypassField() {
        if (!bypassFieldChecked) {
            bypassFieldChecked = true;
            try {
                // net.irisshaders.iris.vertices.ImmediateState#bypass（public static boolean，
                // 26.3 Iris 源码实读确认存在；redirectIrisProgram 的第一道开关就是它）。
                Class<?> cls = Class.forName("net.irisshaders.iris.vertices.ImmediateState");
                Field f = cls.getDeclaredField("bypass");
                f.setAccessible(true);
                bypassField = f;
            } catch (Throwable t) {
                GunMod.LOGGER.info("[TACZ Scope] Iris ImmediateState.bypass not found; vanilla pipeline prewarm will run without it. Shader-pack behavior is unverified.");
            }
        }
        return bypassField;
    }
}
