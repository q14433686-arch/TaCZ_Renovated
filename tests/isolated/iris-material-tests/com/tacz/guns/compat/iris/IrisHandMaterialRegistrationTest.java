package com.tacz.guns.compat.iris;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.tacz.guns.client.model.bedrock.IlluminatedMaterials;
import com.tacz.guns.client.particle.bedrock.particle.data.ParticleDescription;
import com.tacz.guns.client.particle.bedrock.particle.world.SnowstormMaterials;
import com.tacz.guns.client.render.scope.ScopeBodyRenderTypes;
import com.tacz.guns.client.render.scope.ScopePipelinePrewarm;
import com.tacz.guns.client.render.scope.ScopeTextRenderTypes;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.api.v0.IrisProgram;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Production registration methods with fake Minecraft builders and a fake Iris API; no GPU or mixin. */
class IrisHandMaterialRegistrationTest {
    private enum FakePhase { OPAQUE, TRANSLUCENT, SHADOW }
    private enum FakeKey { HAND_CUTOUT, HAND_TRANSLUCENT, HAND_CUTOUT_DIFFUSE, HAND_WATER_DIFFUSE }

    @Test void clippedAddSharesAnOwnedPipelineAndSelectsTheActualPhase() throws Exception {
        resetFixtureState();
        ModList.irisLoaded = true;
        ScopePipelinePrewarm.prepareIrisHandAssignments();
        var desc = new ParticleDescription(ParticleDescription.Material.PARTICLES_ADD);
        var hand = SnowstormMaterials.type(desc, true, true);
        var world = SnowstormMaterials.type(desc, true, false);
        assertSame(hand, world, "this implementation deliberately shares the clipped material");
        var pipeline = hand.pipeline();
        assertEquals("tacz:pipeline/snowstorm_add_clipped", pipeline.getLocation().toString());
        assertEquals(IrisProgram.HAND, IrisApi.INSTANCE.assignments.get(pipeline));
        assertTrue(IrisCompat.ownsHandAssignment(pipeline));
        assertSame(FakeKey.HAND_CUTOUT, IrisWorldPhase.select(true, FakePhase.OPAQUE, FakeKey.HAND_CUTOUT));
        assertSame(FakeKey.HAND_TRANSLUCENT,
                IrisWorldPhase.select(IrisCompat.ownsHandAssignment(world.pipeline()), FakePhase.TRANSLUCENT,
                        FakeKey.HAND_CUTOUT));
        List<Object> visited = new ArrayList<>();
        IrisWorldPhase.<RenderPipeline>withAlternates((p, k) -> visited.add(k), IrisCompat::ownsHandAssignment)
                .accept(pipeline, FakeKey.HAND_CUTOUT);
        assertEquals(List.of(FakeKey.HAND_CUTOUT, FakeKey.HAND_TRANSLUCENT), visited);
    }

    @Test void clippedAlphaAndBlendAlsoShareTheScopeMaterialAndPhaseSelection() throws Exception {
        resetFixtureState();
        ModList.irisLoaded = true;
        ScopePipelinePrewarm.prepareIrisHandAssignments();
        for (var material : List.of(ParticleDescription.Material.PARTICLES_ALPHA,
                ParticleDescription.Material.PARTICLES_BLEND)) {
            var desc = new ParticleDescription(material);
            var hand = SnowstormMaterials.type(desc, true, true);
            var world = SnowstormMaterials.type(desc, true, false);
            assertSame(hand, world, material.toString());
            var pipeline = hand.pipeline();
            assertEquals("tacz:pipeline/scope_flash_translucent_clipped", pipeline.getLocation().toString());
            assertEquals(IrisProgram.HAND, IrisApi.INSTANCE.assignments.get(pipeline));
            assertSame(FakeKey.HAND_WATER_DIFFUSE,
                    IrisWorldPhase.select(IrisCompat.ownsHandAssignment(world.pipeline()), FakePhase.TRANSLUCENT,
                            FakeKey.HAND_CUTOUT_DIFFUSE));
        }
    }

    @Test void ordinaryWorldAndEmissiveAssignmentsAreNotClaimedByTheHandPhaseHook() throws Exception {
        resetFixtureState();
        ModList.irisLoaded = true;
        var ordinary = SnowstormMaterials.type(new ParticleDescription(ParticleDescription.Material.PARTICLES_ADD),
                false, false).pipeline();
        var emissive = SnowstormMaterials.type(new ParticleDescription(ParticleDescription.Material.PARTICLES_EMISSIVE),
                true, false).pipeline();
        assertEquals(IrisProgram.ENTITIES, IrisApi.INSTANCE.assignments.get(ordinary));
        assertEquals(IrisProgram.EMISSIVE_ENTITIES, IrisApi.INSTANCE.assignments.get(emissive));
        assertFalse(IrisCompat.ownsHandAssignment(ordinary));
        assertFalse(IrisCompat.ownsHandAssignment(emissive));
        assertSame(FakeKey.HAND_CUTOUT,
                IrisWorldPhase.select(IrisCompat.ownsHandAssignment(emissive), FakePhase.TRANSLUCENT,
                        FakeKey.HAND_CUTOUT));
    }

    @Test void finalOcularRingPassesExistingDepthWithoutWritingIt() {
        ScopeBodyRenderTypes.finalOcularRing(Identifier.parse("tacz:scope-test"));
        var ring = RenderPipeline.CREATED.get("tacz:pipeline/scope_ring_final");
        assertNotNull(ring);
        assertEquals(new DepthStencilState(CompareOp.ALWAYS_PASS, false), ring.getDepthStencilState());
    }

    @Test void retriesFailedLazyAndCachedAssignmentsWithoutChangingPipelineIdentity() throws Exception {
        resetFixtureState();
        var api = IrisApi.INSTANCE;
        var expected = Set.of(
                "tacz:pipeline/scope_body_clipped", "tacz:pipeline/scope_reticle_clipped",
                "tacz:pipeline/scope_reticle_emissive_clipped", "tacz:pipeline/scope_reticle_emissive",
                "tacz:pipeline/scope_flash_translucent_clipped", "tacz:pipeline/scope_flash_swirl_clipped",
                "tacz:pipeline/scope_text_clipped", "tacz:pipeline/illuminated_cutout_hand",
                "tacz:pipeline/illuminated_translucent_hand", "tacz:pipeline/scope_body_illuminated_hand",
                "tacz:pipeline/snowstorm_add_hand", "tacz:pipeline/snowstorm_add_clipped");
        var rejected = Set.of("tacz:pipeline/scope_reticle_clipped", "tacz:pipeline/scope_text_clipped",
                "tacz:pipeline/illuminated_translucent_hand", "tacz:pipeline/snowstorm_add_clipped");

        // A lazy use before Iris becomes available previously set an attempted
        // flag or cached a pipeline even though the actual assignment failed.
        ModList.irisLoaded = false;
        ScopeBodyRenderTypes.ensureIrisCompatibility();
        ScopeTextRenderTypes.clippedText(Identifier.parse("tacz:font-page"));
        assertFalse(IlluminatedMaterials.prepareIrisHandPipelines());
        assertFalse(SnowstormMaterials.prepareIrisHandPipelines());
        assertTrue(api.attempts.isEmpty());
        var original = Map.copyOf(RenderPipeline.CREATED);
        assertTrue(original.keySet().containsAll(expected));

        ModList.irisLoaded = true;
        api.reject.addAll(rejected);
        ScopePipelinePrewarm.prepareIrisHandAssignments();
        assertEquals(expected, api.attempts.keySet(), "one failed material must not block the others");
        assertEquals(expected.size() - rejected.size(), api.assignments.size());
        for (var location : rejected) assertFalse(api.assignments.containsKey(original.get(location)));

        // The real reflection facade converts an Iris exception into false. It
        // must not cause the outer one-shot warmup to report success.
        api.reject.clear();
        ScopePipelinePrewarm.prepareIrisHandAssignments();
        assertEquals(expected.size(), api.assignments.size());
        assertTrue(api.assignments.values().stream().allMatch(program -> program == IrisProgram.HAND));
        for (var location : expected) {
            var pipeline = original.get(location);
            assertSame(pipeline, RenderPipeline.CREATED.get(location), location + " was rebuilt");
            assertTrue(IrisCompat.ownsHandAssignment(pipeline), location + " is not owned");
            assertTrue(api.attempts.get(location).stream().allMatch(attempt -> attempt == pipeline));
            assertEquals(rejected.contains(location) ? 2 : 1, api.attempts.get(location).size(), location);
        }
        var assignedNames = api.assignments.keySet().stream()
                .map(pipeline -> String.valueOf(pipeline.getLocation())).collect(Collectors.toSet());
        assertEquals(expected, assignedNames); // no world, emissive or final-overlay mapping

        var count = api.attempts.values().stream().mapToInt(java.util.List::size).sum();
        ScopePipelinePrewarm.prepareIrisHandAssignments();
        assertEquals(count, api.attempts.values().stream().mapToInt(java.util.List::size).sum(),
                "a completed registration should not repeat");
    }

    @Test void eachMaterialGroupAloneCanKeepTheWarmupIncomplete() throws Exception {
        for (String failed : Set.of("tacz:pipeline/scope_body_clipped", "tacz:pipeline/scope_text_clipped",
                "tacz:pipeline/illuminated_cutout_hand", "tacz:pipeline/snowstorm_add_hand")) {
            resetFixtureState();
            ModList.irisLoaded = true;
            var api = IrisApi.INSTANCE;
            api.reject.add(failed);
            ScopePipelinePrewarm.prepareIrisHandAssignments();
            assertEquals(11, api.assignments.size(), failed);
            var pipeline = RenderPipeline.CREATED.get(failed);
            assertNotNull(pipeline, failed);
            assertFalse(IrisCompat.ownsHandAssignment(pipeline), failed);

            api.reject.clear();
            ScopePipelinePrewarm.prepareIrisHandAssignments();
            assertEquals(12, api.assignments.size(), failed + " was not retried");
            assertTrue(IrisCompat.ownsHandAssignment(pipeline), failed);
        }
    }

    @Test void aThrownMaterialFactoryDoesNotStopOtherGroupsAndCanRecover() throws Exception {
        resetFixtureState();
        ModList.irisLoaded = true;
        RenderPipeline.REJECT_BUILDS.add("tacz:pipeline/illuminated_cutout_hand");
        var api = IrisApi.INSTANCE;

        ScopePipelinePrewarm.prepareIrisHandAssignments();
        assertEquals(9, api.assignments.size(), "scope, text and Snowstorm should still register");
        assertTrue(api.attempts.containsKey("tacz:pipeline/snowstorm_add_hand"));
        assertFalse(api.attempts.containsKey("tacz:pipeline/illuminated_cutout_hand"));

        RenderPipeline.REJECT_BUILDS.clear();
        ScopePipelinePrewarm.prepareIrisHandAssignments();
        assertEquals(12, api.assignments.size(), "the failed factory must be tried again");
        assertTrue(api.assignments.values().stream().allMatch(p -> p == IrisProgram.HAND));
    }

    @Test void foreignAssignmentDoesNotBecomeOwnedAndOtherGroupsStillRegister() throws Exception {
        resetFixtureState();
        ModList.irisLoaded = true;
        Class.forName(ScopeBodyRenderTypes.class.getName(), true, ScopeBodyRenderTypes.class.getClassLoader());
        var api = IrisApi.INSTANCE;
        var foreign = RenderPipeline.CREATED.get("tacz:pipeline/scope_body_clipped");
        assertNotNull(foreign);
        api.assignments.put(foreign, IrisProgram.ENTITIES);

        ScopePipelinePrewarm.prepareIrisHandAssignments();
        assertEquals(IrisProgram.ENTITIES, api.assignments.get(foreign));
        assertFalse(IrisCompat.ownsHandAssignment(foreign));
        assertEquals(12, api.assignments.size(), "foreign mapping must not stop the other eleven");
        assertEquals(11, api.assignments.values().stream().filter(p -> p == IrisProgram.HAND).count());

        // Simulate the external owner releasing it: the initial failure did not
        // mark warmup complete, so the next attempt can acquire the same object.
        api.assignments.remove(foreign);
        ScopePipelinePrewarm.prepareIrisHandAssignments();
        assertEquals(IrisProgram.HAND, api.assignments.get(foreign));
        assertTrue(IrisCompat.ownsHandAssignment(foreign));
        assertSame(foreign, RenderPipeline.CREATED.get("tacz:pipeline/scope_body_clipped"));
    }

    @Test void earlyRegistrationDefersCompileTouchesUntilAnActiveClientTick() throws Exception {
        resetFixtureState();
        ModList.irisLoaded = true;
        ScopePipelinePrewarm.prepareIrisHandAssignments();
        assertEquals(12, IrisApi.INSTANCE.assignments.size());
        assertTrue(RenderSystem.COMPILED.isEmpty(), "frame-head registration must not compile pipelines");

        ScopePipelinePrewarm.tick(null);
        ScopePipelinePrewarm.tick(new Minecraft()); // no level yet
        assertTrue(RenderSystem.COMPILED.isEmpty());
        var mc = new Minecraft();
        mc.level = new Object();
        ScopePipelinePrewarm.tick(mc);
        var dynamic = Set.of("tacz:pipeline/illuminated_cutout_hand", "tacz:pipeline/illuminated_translucent_hand",
                "tacz:pipeline/scope_body_illuminated_hand", "tacz:pipeline/snowstorm_add_hand",
                "tacz:pipeline/snowstorm_add_clipped");
        for (String name : dynamic) {
            var pipeline = RenderPipeline.CREATED.get(name);
            assertNotNull(pipeline, name);
            assertEquals(1, RenderSystem.COMPILED.stream().filter(candidate -> candidate == pipeline).count(), name);
        }
        ScopePipelinePrewarm.tick(mc);
        for (String name : dynamic) {
            var pipeline = RenderPipeline.CREATED.get(name);
            assertEquals(1, RenderSystem.COMPILED.stream().filter(candidate -> candidate == pipeline).count(),
                    name + " should not remain queued");
        }
    }

    @Test void failedRegistrationRestoresImmediateTouchesAndKeepsEarlierDeferredWork() throws Exception {
        resetFixtureState();
        ModList.irisLoaded = true;
        RenderPipeline.REJECT_BUILDS.add("tacz:pipeline/illuminated_translucent_hand");
        ScopePipelinePrewarm.prepareIrisHandAssignments();
        assertTrue(RenderSystem.COMPILED.isEmpty());
        var earlier = RenderPipeline.CREATED.get("tacz:pipeline/illuminated_cutout_hand");
        assertNotNull(earlier);

        RenderPipeline.REJECT_BUILDS.clear();
        var ordinary = RenderPipeline.builder().withLocation(Identifier.parse("tacz:pipeline/ordinary")).build();
        ScopePipelinePrewarm.touch(ordinary);
        assertEquals(java.util.List.of(ordinary), RenderSystem.COMPILED,
                "an exception must not leave unrelated touches deferred");
        ScopePipelinePrewarm.prepareIrisHandAssignments();
        assertEquals(java.util.List.of(ordinary), RenderSystem.COMPILED,
                "the retry must also defer compilation");
        var mc = new Minecraft();
        mc.level = new Object();
        ScopePipelinePrewarm.tick(mc);
        assertEquals(1, RenderSystem.COMPILED.stream().filter(candidate -> candidate == earlier).count(),
                "work queued before a failure must not be lost");
    }

    /** Reset static state only inside this fake JVM so the failure cases are independent. */
    private static void resetFixtureState() throws Exception {
        var api = IrisApi.INSTANCE;
        api.assignments.clear();
        api.attempts.clear();
        api.reject.clear();
        RenderPipeline.REJECT_BUILDS.clear();
        clearMap(IrisCompat.class, "ASSIGNED_PIPELINES");
        clearMap(IlluminatedMaterials.class, "PIPELINES");
        clearMap(SnowstormMaterials.class, "PIPELINES");
        clearMap(SnowstormMaterials.class, "TYPES");
        clearMap(SnowstormMaterials.class, "OIT");
        set(ScopeBodyRenderTypes.class, null, "irisAssignmentAttempted", false);
        set(ScopeTextRenderTypes.class, null, "irisAssignmentAttempted", false);
        set(ScopePipelinePrewarm.class, null, "loggedIrisAssignmentWarmupFailure", false);
        var field = ScopePipelinePrewarm.class.getDeclaredField("IRIS_HAND_ASSIGNMENTS");
        field.setAccessible(true);
        var warmup = field.get(null);
        set(IrisHandAssignmentWarmup.class, warmup, "complete", false);
        set(IrisHandAssignmentWarmup.class, warmup, "failures", 0);
        set(IrisHandAssignmentWarmup.class, warmup, "retryPending", false);
        set(IrisHandAssignmentWarmup.class, warmup, "retryAtNanos", 0L);
        var deferred = ScopePipelinePrewarm.class.getDeclaredField("DEFERRED_TOUCHES");
        deferred.setAccessible(true);
        ((Set<?>) deferred.get(null)).clear();
        RenderSystem.COMPILED.clear();
    }

    private static void clearMap(Class<?> owner, String name) throws Exception {
        var field = owner.getDeclaredField(name);
        field.setAccessible(true);
        ((Map<?, ?>) field.get(null)).clear();
    }

    private static void set(Class<?> owner, Object target, String name, Object value) throws Exception {
        var field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
