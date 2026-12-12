package cn.sh1rocu.tacz.compat.meshloader.model;

import cn.sh1rocu.tacz.compat.meshloader.MeshFixtures;
import cn.sh1rocu.tacz.compat.meshloader.config.MeshyConfig;
import cn.sh1rocu.tacz.compat.meshloader.render.PolyMeshGpuRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.render.scope.ScopeBodyRenderTypes;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.config.client.RenderConfig;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Actual submission/key code and extracted production bake methods against fake GPU/mask state. */
class PolyMeshSubmissionContractTest {
    private static final Identifier TEXTURE = Identifier.parse("test:gun");
    @BeforeEach void reset() { MeshFixtures.reset(); }

    @Test void firstPersonCutoutUsesTheMaskGateAndTranslucentKeepsItsMaterial() {
        var model = MeshFixtures.model(false, true);
        var snapshot = model.capture(new PoseStack(), 77);
        ScopeBodyRenderTypes.ready = true;
        var collector = new SubmitNodeCollector();
        PolyMeshSubmission.submit(snapshot, collector, TEXTURE, 4, true);
        assertEquals(2, collector.nodes.size());
        assertEquals("clipped", collector.nodes.get(0).type().name());
        assertEquals("translucent", collector.nodes.get(1).type().name());
        assertEquals(1, ScopeBodyRenderTypes.calls);
        assertEquals(4, collector.draw(0).vertices.size());
        assertEquals(4, collector.draw(1).vertices.size());
        assertEquals(77, collector.draw(0).vertices.get(0).light);
    }

    @Test void missingMaskOrNonFirstPersonRetainsTheExistingRenderType() {
        var snapshot = MeshFixtures.model(false, false).capture(new PoseStack(), 77);
        var noMask = new SubmitNodeCollector();
        PolyMeshSubmission.submit(snapshot, noMask, TEXTURE, 0, true);
        assertEquals("cutout", noMask.nodes.get(0).type().name());
        ScopeBodyRenderTypes.ready = true;
        var world = new SubmitNodeCollector();
        PolyMeshSubmission.submit(snapshot, world, TEXTURE, 0, false);
        assertEquals("cutout", world.nodes.get(0).type().name());
        assertEquals(1, ScopeBodyRenderTypes.calls, "world/GUI paths must not even consult the mask");
    }

    @Test void mirroredSubtreeUsesTheSameSubmissionGateAndEmptySnapshotsSubmitNothing() {
        var model = MeshFixtures.model(false, false);
        var snapshot = model.captureSubtree("body", new PoseStack(), 77, true);
        ScopeBodyRenderTypes.ready = true;
        var out = new SubmitNodeCollector();
        PolyMeshSubmission.submit(snapshot, out, TEXTURE, 3, true);
        assertEquals("clipped", out.nodes.get(0).type().name());
        assertEquals(4, out.draw(0).vertices.size());
        var empty = model.captureSubtree("absent", new PoseStack(), 77, true);
        var none = new SubmitNodeCollector();
        PolyMeshSubmission.submit(empty, none, TEXTURE, 3, true);
        assertTrue(none.nodes.isEmpty());
        assertEquals(1, ScopeBodyRenderTypes.calls);
    }

    @Test void deferredCollectorReadsTheOriginalPoseAfterTheCallerMoves() {
        var pose = new PoseStack(); pose.translate(2, 3, 4);
        var snapshot = MeshFixtures.model(false, false).capture(pose, 77);
        var out = new SubmitNodeCollector();
        PolyMeshSubmission.submit(snapshot, out, TEXTURE, 0, false);
        pose.translate(10, 20, 30);
        var first = out.draw(0).vertices.get(0);
        assertArrayEquals(new float[]{2,3,4}, new float[]{first.x,first.y,first.z}, 1e-6f);
    }

    @Test void sameLightSkyToggleImmediatelyRebakesHandAndDefersTheOldBuffer() {
        var rig = new MeshBakeFixture(MeshFixtures.model(true, false));
        int light = LightCoordsUtil.pack(7, 5); // fake GPU quantizes this to block=4, sky=4
        IrisCompat.pack = true;
        assertTrue(rig.hand(light));
        var full = rig.handBone("body");
        assertEquals(0xF000F0, full.light);
        RenderConfig.ILLUMINATED_REAL_SKY.set(true);
        assertTrue(rig.hand(light));
        var realSky = rig.handBone("body");
        assertNotSame(full, realSky);
        assertEquals(LightCoordsUtil.pack(15, 4), realSky.light);
        assertTrue(PolyMeshGpuRenderer.deferred.contains(full));
        assertFalse(full.closed, "an already submitted draw may still refer to it");
        assertTrue(rig.hand(light)); assertSame(realSky, rig.handBone("body"));
        RenderConfig.ILLUMINATED_REAL_SKY.set(false);
        assertTrue(rig.hand(light)); assertEquals(0xF000F0, rig.handBone("body").light);
        assertFalse(realSky.closed);
        PolyMeshGpuRenderer.flush(); assertTrue(full.closed); assertTrue(realSky.closed);
    }

    @Test void handPolicyChangeIsNotHiddenByASimultaneousEnvironmentTransition() {
        var rig = new MeshBakeFixture(MeshFixtures.model(true, false));
        IrisCompat.pack = true;
        assertTrue(rig.hand(LightCoordsUtil.pack(0, 4)));
        var full = rig.handBone("body");
        rig.ageHand(50);
        RenderConfig.ILLUMINATED_REAL_SKY.set(true);
        assertTrue(rig.hand(LightCoordsUtil.pack(8, 8)));
        var realSky = rig.handBone("body");
        assertNotSame(full, realSky, "the light throttle must not postpone a simultaneous policy change");
        assertEquals(LightCoordsUtil.pack(15, 8), realSky.light);
        rig.ageHand(50);
        RenderConfig.ILLUMINATED_REAL_SKY.set(false);
        assertTrue(rig.hand(LightCoordsUtil.pack(12, 12)));
        assertNotSame(realSky, rig.handBone("body"));
        assertEquals(0xF000F0, rig.handBone("body").light);
    }

    @Test void handLightTransitionsRemainThrottledButGenerationChangesAreImmediate() {
        var rig = new MeshBakeFixture(MeshFixtures.model(true, false));
        int firstLight = LightCoordsUtil.pack(0, 0), nextLight = LightCoordsUtil.pack(8, 8);
        assertTrue(rig.hand(firstLight));
        var original = rig.handBone("body");
        rig.ageHand(50);
        assertTrue(rig.hand(nextLight)); assertSame(original, rig.handBone("body"));
        rig.ageHand(1100);
        assertTrue(rig.hand(nextLight)); assertNotSame(original, rig.handBone("body"));
        var next = rig.handBone("body");
        PolyMeshGpuRenderer.generation++;
        assertTrue(rig.hand(nextLight)); assertNotSame(next, rig.handBone("body"));
        assertTrue(PolyMeshGpuRenderer.deferred.contains(next));
    }

    @Test void worldCacheKeysBothEnvironmentAndEmissiveModeAndEvictsDeferred() {
        MeshyConfig.GPU_LIGHT_CACHE_SIZE.set(2);
        IrisCompat.pack = true;
        var rig = new MeshBakeFixture(MeshFixtures.model(true, false));
        int light = LightCoordsUtil.pack(0, 4);
        var full = rig.world(light);
        assertEquals(0xF000F0, full.get("body").light);
        RenderConfig.ILLUMINATED_REAL_SKY.set(true);
        var real = rig.world(light);
        assertNotSame(full, real); assertEquals(LightCoordsUtil.pack(15,4), real.get("body").light);
        RenderConfig.ILLUMINATED_REAL_SKY.set(false);
        assertSame(full, rig.world(light), "the old light/mode key is reusable");
        var third = rig.world(LightCoordsUtil.pack(8, 8));
        assertNotNull(third);
        assertTrue(PolyMeshGpuRenderer.deferred.contains(real.get("body")));
        assertFalse(real.get("body").closed);
    }

    @Test void budgetAndBakeFailureFallBackWithoutKeepingBrokenBuffers() {
        var rig = new MeshBakeFixture(MeshFixtures.model(true, false));
        PolyMeshGpuRenderer.reserve = 0;
        assertNull(rig.world(0));
        PolyMeshGpuRenderer.reserve = 1; PolyMeshGpuRenderer.fail = true;
        assertNull(rig.world(0)); assertFalse(rig.hand(0));
        PolyMeshGpuRenderer.fail = false; PolyMeshGpuRenderer.reserve = 1;
        assertNotNull(rig.world(0)); assertTrue(rig.hand(0));
    }

    @Test void clockRewindCannotKeepADifferentLightKeyIndefinitely() {
        var a = new PolyMeshLightKey(1, 2, false);
        var b = new PolyMeshLightKey(3, 2, false);
        assertTrue(b.canReuseHand(a, 999));
        assertFalse(b.canReuseHand(a, 1000));
        assertFalse(b.canReuseHand(a, -1));
        assertFalse(new PolyMeshLightKey(1, 5, false).canReuseHand(a, 1));
        assertFalse(new PolyMeshLightKey(3, 5, true).canReuseHand(a, 1));
        assertTrue(a.canReuseHand(a, -1));
    }
}
