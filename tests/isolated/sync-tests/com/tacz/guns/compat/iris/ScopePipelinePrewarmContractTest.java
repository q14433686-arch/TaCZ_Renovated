package com.tacz.guns.compat.iris;

import com.tacz.guns.GunMod;
import com.tacz.guns.compat.voxy.VoxyCompat;
import com.tacz.guns.compat.voxy.VoxyScopePipelineCompat;
import com.tacz.guns.config.client.RenderConfig;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.pipeline.PipelineManager;
import net.irisshaders.iris.shaderpack.materialmap.NamespacedId;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

/** Actual prewarm coordinator, with synthetic Iris/Voxy/config and a recording logger. No real mixin/GPU. */
class ScopePipelinePrewarmContractTest {
    private static final NamespacedId MAIN = new NamespacedId("minecraft", "overworld");
    private static final NamespacedId SCOPE = new NamespacedId("tacz", "scope_pip");
    private final Object main = new Object();

    @BeforeEach void reset() throws Exception {
        for (String name : new String[]{"scopeDimensionId", "getPipelineManager", "getPipelineNullable",
                "preparePipeline", "getCurrentDimension", "pipelinesMapField", "prewarmedAgainst"}) set(name, null);
        for (String name : new String[]{"idResolveFailed", "handlesResolved", "handlesFailed", "voxyStackSettled",
                "buildingScopePipeline", "shadowHookRanDuringBuild", "loggedPrewarm"}) set(name, false);
        Iris.manager = new PipelineManager(); Iris.dimension = MAIN;
        Iris.manager.register(MAIN, main); Iris.manager.pipeline = main;
        ModList.irisLoaded = IrisCompat.pack = true;
        VoxyCompat.system = null; VoxyScopePipelineCompat.available = VoxyScopePipelineCompat.built = VoxyScopePipelineCompat.failEnsure = false;
        RenderConfig.SCOPE_PIP_SHADOW_SCALE = new ModConfigSpec.DoubleValue(0.5);
        GunMod.LOGGER.reset();
    }

    @Test void failedScopePrepareStillRestoresTheMainPipelineAndClosesTheWindow() {
        Iris.manager.failAfterScopeSwitch = true;
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertSame(main, Iris.manager.pipeline);
        assertEquals(java.util.List.of(SCOPE, MAIN), Iris.manager.calls);
        assertEquals(java.util.List.of(true, false), Iris.manager.buildingWindowAtCall);
        assertFalse(IrisScopePipelineCompat.isBuildingScopePipeline());
        assertTrue(GunMod.LOGGER.messages.stream().anyMatch(s -> s.contains("Failed to pre-build")));
    }

    @Test void missingRealDimensionDoesNotSwitchCurrentPipeline() {
        Iris.dimension = null;
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertSame(main, Iris.manager.pipeline);
        assertTrue(Iris.manager.calls.isEmpty());
        assertFalse(IrisScopePipelineCompat.isBuildingScopePipeline());
    }

    @Test void absentScopeWithoutHookWarnsOnceButReusesThePreparedPipeline() {
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertSame(main, Iris.manager.pipeline);
        assertEquals(java.util.List.of(SCOPE, MAIN), Iris.manager.calls);
        assertTrue(GunMod.LOGGER.messages.stream().anyMatch(s -> s.contains("shadow") && s.contains("hook")));
        long count = GunMod.LOGGER.messages.stream().filter(s -> s.contains("shadow") && s.contains("hook")).count();
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertEquals(count, GunMod.LOGGER.messages.stream().filter(s -> s.contains("shadow") && s.contains("hook")).count());
        assertEquals(2, Iris.manager.calls.size());
    }

    @Test void recordedInterceptionDoesNotTriggerMissingHookWarning() throws Exception {
        assertNotNull(IrisScopePipelineCompat.class.getMethod("noteShadowResolutionIntercepted"));
        Iris.manager.interceptScope = true;
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertFalse(GunMod.LOGGER.messages.stream().anyMatch(s -> s.contains("shadow") && s.contains("hook")));
    }

    @Test void fullScaleAndCachedScopeDoNotRequireHookReceipt() throws Exception {
        RenderConfig.SCOPE_PIP_SHADOW_SCALE = new ModConfigSpec.DoubleValue(1.0);
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertFalse(GunMod.LOGGER.messages.stream().anyMatch(s -> s.contains("shadow") && s.contains("hook")));
        reset(); Iris.manager.register(SCOPE, new Object());
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertFalse(GunMod.LOGGER.messages.stream().anyMatch(s -> s.contains("shadow") && s.contains("hook")));
        assertSame(main, Iris.manager.pipeline);
    }

    @Test void dimensionChangeCanReuseTheCachedScopePipelineUntilTheCacheIsRebuilt() {
        // This fixture models the fixed Iris PipelineManager's per-ID cache. A new
        // real dimension is not the same ID as our fixed tacz:scope_pip ID.
        Iris.manager.interceptScope = true;
        IrisScopePipelineCompat.prewarmIfNeeded();
        Object firstScope = IrisScopePipelineCompat.scopePipeline();
        assertNotNull(firstScope);
        assertEquals(1, Iris.manager.scopeBuilds);
        assertSame(main, Iris.manager.pipeline);

        NamespacedId nether = new NamespacedId("minecraft", "the_nether");
        Object netherPipeline = new Object();
        Iris.dimension = nether;
        Iris.manager.register(nether, netherPipeline);
        Iris.manager.pipeline = netherPipeline;
        RenderConfig.SCOPE_PIP_SHADOW_SCALE = new ModConfigSpec.DoubleValue(0.25);
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertSame(firstScope, IrisScopePipelineCompat.scopePipeline(),
                "changing the main dimension alone need not rebuild the scope ID");
        assertEquals(1, Iris.manager.scopeBuilds);
        assertSame(netherPipeline, Iris.manager.pipeline);
        assertEquals(java.util.List.of(SCOPE, MAIN, SCOPE, nether), Iris.manager.calls);

        // A fresh manager represents a separately rebuilt cache, not a claim that
        // any particular reload or dimension transition performs that rebuild.
        Iris.manager = new PipelineManager();
        Iris.manager.interceptScope = true;
        Object rebuiltNether = new Object();
        Iris.manager.register(nether, rebuiltNether);
        Iris.manager.pipeline = rebuiltNether;
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertNotSame(firstScope, IrisScopePipelineCompat.scopePipeline());
        assertEquals(1, Iris.manager.scopeBuilds);
        assertSame(rebuiltNether, Iris.manager.pipeline);
    }

    @Test void voxyFailureDoesNotLeaveTheScopePipelineCurrent() {
        VoxyCompat.system = new Object(); VoxyScopePipelineCompat.available = true; VoxyScopePipelineCompat.failEnsure = true;
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertSame(main, Iris.manager.pipeline);
        assertFalse(IrisScopePipelineCompat.isBuildingScopePipeline());
    }

    @Test void restorationFailureIsReportedAndIsNotClaimedAsSuccess() {
        Iris.manager.failBeforeRestore = true;
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertNotSame(main, Iris.manager.pipeline);
        assertEquals(java.util.List.of(SCOPE, MAIN), Iris.manager.calls);
        assertEquals(java.util.List.of(true, false), Iris.manager.buildingWindowAtCall);
        assertFalse(IrisScopePipelineCompat.isBuildingScopePipeline());
        assertTrue(GunMod.LOGGER.messages.stream().anyMatch(s -> s.contains("Failed to restore the main Iris pipeline")));
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertEquals(2, Iris.manager.calls.size()); // failure disables repeated prewarm attempts
    }

    @Test void simultaneousBuildAndRestoreFailuresPreserveBothDiagnostics() {
        Iris.manager.failAfterScopeSwitch = true;
        Iris.manager.failBeforeRestore = true;
        IrisScopePipelineCompat.prewarmIfNeeded();
        int warning = -1;
        for (int i = 0; i < GunMod.LOGGER.messages.size(); i++) {
            if (GunMod.LOGGER.messages.get(i).contains("Failed to pre-build")) warning = i;
        }
        assertTrue(warning >= 0);
        Throwable failure = (Throwable) GunMod.LOGGER.args.get(warning)[0];
        assertTrue(failure.getCause().getMessage().contains("after current pipeline changed"));
        assertEquals(1, failure.getSuppressed().length);
        assertTrue(failure.getSuppressed()[0].getCause().getMessage().contains("restore failed"));
        assertFalse(IrisScopePipelineCompat.isBuildingScopePipeline());
    }

    @Test void absentIrisOrShaderPackCannotSwitchTheCurrentPipeline() {
        ModList.irisLoaded = false;
        IrisScopePipelineCompat.prewarmIfNeeded();
        ModList.irisLoaded = true; IrisCompat.pack = false;
        IrisScopePipelineCompat.prewarmIfNeeded();
        assertSame(main, Iris.manager.pipeline);
        assertTrue(Iris.manager.calls.isEmpty());
    }

    private static void set(String name, Object value) throws Exception {
        Field field = IrisScopePipelineCompat.class.getDeclaredField(name);
        field.setAccessible(true); field.set(null, value);
    }
}
