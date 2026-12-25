package com.tacz.guns.client.render.light;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.block.entity.DisplayRackBlockEntity;
import com.tacz.guns.client.particle.NativeMuzzleEffects;
import com.tacz.guns.client.render.scope.ScopePipRenderer;
import com.tacz.guns.client.renderer.block.DisplayRackRenderer;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.config.client.RenderConfig;
import com.tacz.guns.util.time.GunTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Actual light/frame/rack production classes against small, deliberately non-Minecraft fixtures.
 * Terrain projection, event dispatch, models, GPU and the world itself are test doubles. */
class WorldFlashExtractionContractTest {
    private final Minecraft mc = Minecraft.getInstance();
    private ClientLevel world;
    private DisplayRackRenderer<DisplayRackBlockEntity> renderer;

    @BeforeEach void setup() {
        GunTime.generation = 1;
        NativeMuzzleEffects.clear();
        world = new ClientLevel();
        mc.level = world;
        mc.player = null;
        mc.gameRenderer.camera.pos = new Vec3(.5, .5, 3);
        mc.models.models.model.parts.clear();
        ScopePipRenderer.pip = false;
        IrisCompat.shadow = IrisCompat.pack = false;
        RenderConfig.MUZZLE_SURFACE_LIGHT.value = RenderConfig.EXPLOSION_SURFACE_LIGHT.value = true;
        RenderConfig.DEBUG_DISABLE_MUZZLE_FLASH.value = false;
        GunTime.now = 1000;
        SurfaceProjection.drawn = 0;
        SurfaceProjection.model = null;
        ItemStackRenderState.LIGHTS.clear();
        renderer = new DisplayRackRenderer<>(null);
    }

    private LevelRenderState state() {
        var state = new LevelRenderState();
        state.cameraRenderState.pos = mc.gameRenderer.camera.pos;
        return state;
    }
    private void blast() {
        SurfaceLights.explosion(new ClientboundExplodePacket(new Vec3(.5, .5, 2), 4, 0,
                java.util.Optional.of(new ParticleTypes.Effect(ParticleTypes.EXPLOSION))));
    }
    private void extract(LevelRenderState state) {
        WorldFlashFrame.extract(new ExtractLevelRenderStateEvent(world, state));
    }
    private EntityRenderState entity(int light) {
        var e = new EntityRenderState();
        e.x = .5; e.y = .5; e.z = 1; e.boundingBoxHeight = 0; e.lightCoords = light;
        return e;
    }
    private BlockEntityRenderState block(int light) {
        var b = new BlockEntityRenderState();
        b.blockPos = new BlockPos(0, 0, 0); b.lightCoords = light;
        return b;
    }
    private DisplayRackRenderer.State rack(boolean glow, Direction... directions) {
        var rack = new DisplayRackBlockEntity();
        rack.level = world; rack.glow = glow; rack.light = LightCoordsUtil.pack(0, 7);
        for (var direction : directions) {
            rack.items.add(new ItemStack(new Item()));
            rack.directions.add(direction);
        }
        var state = renderer.createRenderState();
        renderer.extractRenderState(rack, state, 0, mc.gameRenderer.camera.pos, null);
        return state;
    }
    private BakedQuad quad(int emission) {
        return new BakedQuad(new Vector3f(0, 0, 1), new Vector3f(1, 0, 1),
                new Vector3f(1, 1, 1), new Vector3f(0, 1, 1),
                UVPair.pack(.1f, .2f), UVPair.pack(.3f, .2f), UVPair.pack(.3f, .4f), UVPair.pack(.1f, .4f),
                Direction.SOUTH, new BakedQuad.MaterialInfo(emission, false, new BakedQuad.Sprite(Identifier.parse("tacz:atlas"))));
    }
    private void model(List<BakedQuad> quads) {
        var part = new BlockStateModelPart();
        part.sides.put(Direction.SOUTH, quads);
        mc.models.models.model.parts.add(part);
    }
    private void submitRack(DisplayRackRenderer.State rack, LevelRenderState state, SubmitNodeCollector out) {
        renderer.submit(rack, new PoseStack(), out, state.cameraRenderState);
    }

    @Test void snapshotDoesNotReadWorldDuringSubmitAndRestoresBothReceiverTypes() {
        var state = state();
        int old = LightCoordsUtil.pack(0, 9);
        var e = entity(old); var b = block(old);
        state.entityRenderStates.add(e); state.blockEntityRenderStates.add(b);
        blast(); extract(state);
        int readCount = world.reads;
        assertTrue(readCount > 0);
        world.forbidReads = true;
        var out = new SubmitNodeCollector();
        WorldFlashFrame.submitWorld(state, () -> {
            assertNotNull(WorldFlashFrame.current());
            assertTrue(LightCoordsUtil.block(e.lightCoords) > 0);
            assertTrue(LightCoordsUtil.block(b.lightCoords) > 0);
            assertEquals(9, LightCoordsUtil.sky(e.lightCoords));
            SurfaceLights.submit(out, state.cameraRenderState.pos);
        });
        assertEquals(old, e.lightCoords); assertEquals(old, b.lightCoords);
        assertEquals(readCount, world.reads);
        assertEquals(1, out.nodes.size());
        out.draw();
        assertEquals(1, SurfaceProjection.drawn);
        assertNull(WorldFlashFrame.current());
    }

    @Test void laterHigherBlockAndSkyLightAreNotOverwritten() {
        var state = state();
        var e = entity(LightCoordsUtil.pack(0, 4));
        var b = block(LightCoordsUtil.pack(0, 4));
        state.entityRenderStates.add(e); state.blockEntityRenderStates.add(b);
        blast(); extract(state);
        e.lightCoords = LightCoordsUtil.pack(15, 3);
        b.lightCoords = LightCoordsUtil.pack(2, 8);
        int entityBefore = e.lightCoords, blockBefore = b.lightCoords;
        WorldFlashFrame.submitWorld(state, () -> {
            assertEquals(entityBefore, e.lightCoords);
            assertTrue(LightCoordsUtil.block(b.lightCoords) > 2);
            assertEquals(8, LightCoordsUtil.sky(b.lightCoords));
        });
        assertEquals(entityBefore, e.lightCoords); assertEquals(blockBefore, b.lightCoords);
    }

    @Test void extractionAndVanillaResetClearAReusedState() {
        var state = state(); var e = entity(0); state.entityRenderStates.add(e);
        blast(); extract(state);
        WorldFlashFrame.submitWorld(state, () -> assertNotNull(WorldFlashFrame.current()));
        SurfaceLights.clear(); extract(state);
        WorldFlashFrame.submitWorld(state, () -> { assertNull(WorldFlashFrame.current()); assertEquals(0, e.lightCoords); });
        blast(); extract(state);
        state.reset();
        state.entityRenderStates.add(e);
        WorldFlashFrame.submitWorld(state, () -> assertNull(WorldFlashFrame.current()));
    }

    @Test void mismatchedWorldCannotReuseAnOldPulseOrSnapshot() {
        var state = state(); blast(); extract(state);
        var old = world;
        world = new ClientLevel(); mc.level = world;
        WorldFlashFrame.extract(new ExtractLevelRenderStateEvent(old, state));
        WorldFlashFrame.submitWorld(state, () -> assertNull(WorldFlashFrame.current()));
        assertEquals(0, SurfaceLights.diagnostics().active());
        blast(); extract(state);
        WorldFlashFrame.submitWorld(state, () -> assertNotNull(WorldFlashFrame.current()));
    }

    @Test void pulseBeforeExtractionIsVisibleButLatePulseWaitsForNextSnapshot() {
        var state = state(); extract(state);
        blast();
        WorldFlashFrame.submitWorld(state, () -> assertNull(WorldFlashFrame.current()));
        extract(state);
        WorldFlashFrame.submitWorld(state, () -> assertNotNull(WorldFlashFrame.current()));
        SurfaceLights.clear();
        // A resource/session clear invalidates a captured frame rather than reusing it.
        WorldFlashFrame.submitWorld(state, () -> assertNull(WorldFlashFrame.current()));
        extract(state);
        WorldFlashFrame.submitWorld(state, () -> assertNull(WorldFlashFrame.current()));
    }

    @Test void ninetySixObjectRaysPrioritizeEntitiesBeforeBlockEntities() {
        var state = state();
        for (int i = 0; i < 100; i++) state.entityRenderStates.add(entity(0));
        var b = block(0); state.blockEntityRenderStates.add(b);
        blast(); extract(state);
        assertEquals(96, world.clips);
        WorldFlashFrame.submitWorld(state, () -> {
            for (int i = 0; i < 100; i++) {
                assertEquals(i < 96, LightCoordsUtil.block(state.entityRenderStates.get(i).lightCoords) > 0, "entity " + i);
            }
            assertEquals(0, b.lightCoords);
        });
    }

    @Test void slotProbesFollowEntityBudgetAndRepeatedFacingOrder() {
        var state = state();
        for (int i = 0; i < 95; i++) state.entityRenderStates.add(entity(0));
        var rack = rack(false, Direction.SOUTH, Direction.NORTH, Direction.SOUTH);
        state.blockEntityRenderStates.add(rack);
        blast(); extract(state);
        assertEquals(96, world.clips);
        world.forbidReads = true;
        WorldFlashFrame.submitWorld(state, () -> submitRack(rack, state, new SubmitNodeCollector()));
        assertEquals(3, ItemStackRenderState.LIGHTS.size());
        assertTrue(LightCoordsUtil.block(ItemStackRenderState.LIGHTS.get(0)) > 0);
        assertEquals(0, LightCoordsUtil.block(ItemStackRenderState.LIGHTS.get(1)));
        assertEquals(0, LightCoordsUtil.block(ItemStackRenderState.LIGHTS.get(2)));
        assertTrue(ItemStackRenderState.LIGHTS.stream().allMatch(l -> LightCoordsUtil.sky(l) == 7));
    }

    @Test void onlyFirstSixteenAdmittedRackModelsAreFrozen() {
        model(List.of(quad(0)));
        var state = state(); var racks = new ArrayList<DisplayRackRenderer.State>();
        for (int i = 0; i < 20; i++) { var rack = rack(false); racks.add(rack); state.blockEntityRenderStates.add(rack); }
        blast(); extract(state);
        assertEquals(16, world.clips);
        mc.models.models.model.parts.clear(); // the frozen faces must not re-query the model
        world.forbidReads = true;
        var out = new SubmitNodeCollector();
        WorldFlashFrame.submitWorld(state, () -> racks.forEach(r -> submitRack(r, state, out)));
        assertEquals(16, out.nodes.size());
        assertEquals(16, out.draw());
    }

    @Test void surfaceRayBudgetIsSeparateAndStopsAtNinetySix() {
        model(java.util.Collections.nCopies(110, quad(0)));
        var state = state(); var first = rack(false); var second = rack(false);
        state.blockEntityRenderStates.add(first); state.blockEntityRenderStates.add(second);
        blast(); extract(state);
        assertEquals(96, world.clips);
        world.forbidReads = true;
        var out = new SubmitNodeCollector();
        WorldFlashFrame.submitWorld(state, () -> { submitRack(first, state, out); submitRack(second, state, out); });
        assertEquals(1, out.nodes.size());
        assertEquals(96, out.draw());
    }

    @Test void rackScansAtMostTwoHundredFiftySixQuadsEvenIfTheyEmitLight() {
        var faces = new ArrayList<BakedQuad>(java.util.Collections.nCopies(256, quad(15)));
        faces.add(quad(0)); model(faces);
        var state = state(); var rack = rack(false); state.blockEntityRenderStates.add(rack);
        blast(); extract(state);
        assertEquals(0, world.clips);
        var out = new SubmitNodeCollector();
        WorldFlashFrame.submitWorld(state, () -> submitRack(rack, state, out));
        assertTrue(out.nodes.isEmpty());
    }

    @Test void glowingRackSlotsStayFullbrightWithoutSpendingObjectRays() {
        var state = state(); var rack = rack(true, Direction.SOUTH, Direction.NORTH);
        state.blockEntityRenderStates.add(rack);
        blast(); extract(state);
        assertEquals(0, world.clips);
        WorldFlashFrame.submitWorld(state, () -> submitRack(rack, state, new SubmitNodeCollector()));
        assertEquals(List.of(LightCoordsUtil.FULL_BRIGHT, LightCoordsUtil.FULL_BRIGHT), ItemStackRenderState.LIGHTS);
    }

    @Test void pipThenMainWithConsumedListsDoesNotLeakLightIntoPip() {
        var state = state(); var e = entity(0); var rack = rack(false, Direction.SOUTH);
        state.entityRenderStates.add(e); state.blockEntityRenderStates.add(rack);
        blast(); extract(state);
        var pipOut = new SubmitNodeCollector();
        ScopePipRenderer.pip = true;
        WorldFlashFrame.submitWorld(state, () -> {
            assertNull(WorldFlashFrame.current()); assertEquals(0, e.lightCoords);
            submitRack(rack, state, pipOut);
            SurfaceLights.submit(pipOut, state.cameraRenderState.pos);
            state.entityRenderStates.clear(); state.blockEntityRenderStates.clear();
        });
        ScopePipRenderer.pip = false;
        assertTrue(pipOut.nodes.isEmpty());
        var mainOut = new SubmitNodeCollector();
        WorldFlashFrame.submitWorld(state, () -> {
            assertNotNull(WorldFlashFrame.current());
            assertEquals(0, e.lightCoords); // PIP consumed the states; main reuses its unlit nodes
            SurfaceLights.submit(mainOut, state.cameraRenderState.pos);
        });
        assertEquals(1, mainOut.nodes.size());
    }

    @Test void shadowAndPipNestedInMainTemporarilySuspendOverridesEvenOnException() {
        var state = state(); var e = entity(0); state.entityRenderStates.add(e);
        blast(); extract(state);
        var outerFailure = new IllegalStateException("outer");
        assertSame(outerFailure, assertThrows(IllegalStateException.class, () -> WorldFlashFrame.submitWorld(state, () -> {
            assertTrue(LightCoordsUtil.block(e.lightCoords) > 0);
            int outerLight = e.lightCoords;
            IrisCompat.shadow = true;
            var innerFailure = new IllegalArgumentException("shadow");
            try {
                assertSame(innerFailure, assertThrows(IllegalArgumentException.class, () -> WorldFlashFrame.submitWorld(state, () -> {
                    assertNull(WorldFlashFrame.current()); assertEquals(0, e.lightCoords); throw innerFailure;
                })));
            } finally { IrisCompat.shadow = false; }
            assertEquals(outerLight, e.lightCoords);
            ScopePipRenderer.pip = true;
            try { WorldFlashFrame.submitWorld(state, () -> { assertNull(WorldFlashFrame.current()); assertEquals(0, e.lightCoords); }); }
            finally { ScopePipRenderer.pip = false; }
            assertEquals(outerLight, e.lightCoords);
            throw outerFailure;
        })));
        assertEquals(0, e.lightCoords);
        assertNull(WorldFlashFrame.current());
    }

    @Test void noFrameNestedInMainAlsoSuspendsTheOuterReceiverChanges() {
        var state = state(); var e = entity(0); state.entityRenderStates.add(e);
        var empty = state(); empty.entityRenderStates.add(e);
        blast(); extract(state);
        WorldFlashFrame.submitWorld(state, () -> {
            int outer = e.lightCoords; assertTrue(LightCoordsUtil.block(outer) > 0);
            WorldFlashFrame.submitWorld(empty, () -> { assertNull(WorldFlashFrame.current()); assertEquals(0, e.lightCoords); });
            assertEquals(outer, e.lightCoords);
        });
        assertEquals(0, e.lightCoords);
    }

    @Test void collisionAllowsOnlyMissOrMatchingSelfFace() {
        var pos = new BlockPos(0, 0, 0);
        var source = new WorldFlashFrame.Source(new SpillField(new Vec3(.5, .5, 2), Vec3.ZERO, 6), .9f, 0xffffff);
        var sampler = new WorldFlashFrame.Sampler(world, List.of(source), List.of(), SurfaceLights.generation(), GunTime.epoch());
        world.hit = target -> new BlockHitResult(HitResult.Type.BLOCK, pos, Direction.SOUTH, target);
        assertEquals(0, sampler.light(0, .5, .5, 1, null, null));
        assertTrue(LightCoordsUtil.block(sampler.light(0, .5, .5, 1, pos, null)) > 0);
        assertTrue(LightCoordsUtil.block(sampler.light(0, .5, .5, 1, pos, Direction.SOUTH)) > 0);
        world.hit = target -> new BlockHitResult(HitResult.Type.BLOCK, pos, Direction.NORTH, target);
        assertEquals(0, sampler.light(0, .5, .5, 1, pos, Direction.SOUTH));
        world.hit = target -> new BlockHitResult(HitResult.Type.BLOCK, new BlockPos(0, 0, 1), Direction.SOUTH, target);
        assertEquals(0, sampler.light(0, .5, .5, 1, pos, Direction.SOUTH));
    }

    @Test void expiredOrDisabledPulsesProduceNoFurtherFrame() {
        var state = state(); blast(); extract(state);
        GunTime.now += 321; extract(state);
        WorldFlashFrame.submitWorld(state, () -> assertNull(WorldFlashFrame.current()));
        blast(); RenderConfig.EXPLOSION_SURFACE_LIGHT.value = false; extract(state);
        WorldFlashFrame.submitWorld(state, () -> assertNull(WorldFlashFrame.current()));
    }

    @Test void firstNativeSessionSyncDoesNotEraseAnAlreadyExtractedBlast() {
        var state = state(); var e = entity(0); state.entityRenderStates.add(e);
        blast(); extract(state);
        assertEquals(1, SurfaceLights.diagnostics().active());
        WorldFlashFrame.submitWorld(state, () -> {
            assertTrue(LightCoordsUtil.block(e.lightCoords) > 0);
            // These are production method bodies with fixture fields, not the full native renderer.
            NativeMuzzleEffects.synchronizeForTest();
            assertNotNull(WorldFlashFrame.current());
            assertEquals(1, SurfaceLights.diagnostics().active());
        });
    }

    @Test void switchOrEpochChangeBeforeSubmitRejectsTheOldFrame() {
        var state = state(); var e = entity(0); state.entityRenderStates.add(e);
        blast(); extract(state);
        mc.level = new ClientLevel();
        WorldFlashFrame.submitWorld(state, () -> { assertNull(WorldFlashFrame.current()); assertEquals(0, e.lightCoords); });
        mc.level = world; // switching back does not change the explicit epoch yet
        GunTime.generation++;
        WorldFlashFrame.submitWorld(state, () -> { assertNull(WorldFlashFrame.current()); assertEquals(0, e.lightCoords); });
        extract(state); // synchronization drops pulses from the previous epoch
        assertEquals(0, SurfaceLights.diagnostics().active());
        WorldFlashFrame.submitWorld(state, () -> assertNull(WorldFlashFrame.current()));
    }

    @Test void reloadAfterNodesAreQueuedSuppressesTheirStaleGeometry() {
        model(List.of(quad(0)));
        var state = state(); var rack = rack(false); state.blockEntityRenderStates.add(rack);
        blast(); extract(state);
        var out = new SubmitNodeCollector();
        WorldFlashFrame.submitWorld(state, () -> {
            submitRack(rack, state, out);
            SurfaceLights.submit(out, state.cameraRenderState.pos);
        });
        assertEquals(2, out.nodes.size());
        NativeMuzzleEffects.clear(); // the real resource-reload path calls this
        assertEquals(0, out.draw());
        assertEquals(0, SurfaceProjection.drawn);
    }

    @Test void cutoutPlantModelOverlayUsesAtlasQuadsAndFullBrightAdditiveVertices() {
        var atlas = Identifier.parse("minecraft:textures/atlas/blocks.png");
        SurfaceProjection.model = new SurfaceProjection.ModelBlock(new BlockPos(2, 3, 4), Vec3.ZERO,
                List.of(new SurfaceProjection.ModelFace(quad(0), atlas, .64f)));
        var state = state();
        blast(); extract(state);
        var out = new SubmitNodeCollector();
        WorldFlashFrame.submitWorld(state, () -> SurfaceLights.submit(out, state.cameraRenderState.pos));
        assertEquals(2, out.nodes.size()); // terrain decal + cutout model overlay
        assertEquals("surface", out.types.get(0).name);
        // Block models contain both faces per cross plane; they must use the culled surface pass,
        // otherwise the mirrored back-face texture stacks over the front one.
        assertEquals("surface_model", out.types.get(1).name);
        assertEquals(1, out.draw()); // one quad, four vertices; fake Patch draws none
        var vertices = out.lastVertices;
        assertEquals(4, vertices.size());
        for (var v : vertices) {
            assertEquals(LightCoordsUtil.FULL_BRIGHT, v.light);
            assertEquals(0, v.overlay);
            assertEquals(255, v.color >>> 24);
            assertTrue(v.u >= .1f && v.u <= .31f, "atlas U must come from the quad");
            assertTrue(v.v >= .2f && v.v <= .41f, "atlas V must come from the quad");
            assertEquals(0f, v.nx, 1e-6f);
            assertEquals(0f, v.ny, 1e-6f);
            assertEquals(1f, v.nz, 1e-6f);
            assertTrue(v.x >= 0f && v.x <= 1f, "local quad x is preserved");
            assertTrue(v.y >= 0f && v.y <= 1f, "local quad y is preserved");
            assertEquals(1f, v.z, 1e-6f); // the face's local z; fixture matrices are identity stand-ins
        }
    }

    @Test void directClearInsideMainSubmissionImmediatelyRestoresReceiverStates() {
        var state = state(); var e = entity(0); var b = block(0);
        state.entityRenderStates.add(e); state.blockEntityRenderStates.add(b);
        blast(); extract(state);
        WorldFlashFrame.submitWorld(state, () -> {
            assertTrue(LightCoordsUtil.block(e.lightCoords) > 0);
            assertTrue(LightCoordsUtil.block(b.lightCoords) > 0);
            NativeMuzzleEffects.clear();
            // Inspect before current(): the clear itself must undo the active overrides.
            assertEquals(0, e.lightCoords);
            assertEquals(0, b.lightCoords);
            assertNull(WorldFlashFrame.current());
        });
        assertEquals(0, e.lightCoords); assertEquals(0, b.lightCoords);
    }

    @Test void receiverChangesMadeDuringSubmissionAreNotOverwrittenByRestore() {
        var state = state(); var e = entity(0); var b = block(0);
        state.entityRenderStates.add(e); state.blockEntityRenderStates.add(b);
        blast(); extract(state);
        int other = LightCoordsUtil.pack(15, 13);
        WorldFlashFrame.submitWorld(state, () -> { e.lightCoords = other; b.lightCoords = other; });
        assertEquals(other, e.lightCoords); assertEquals(other, b.lightCoords);
    }

    @Test void restoreKeepsAnotherRenderersSkyChangeWhileRemovingOnlyOurBlockFloor() {
        var state = state(); var e = entity(LightCoordsUtil.pack(0, 4)); state.entityRenderStates.add(e);
        blast(); extract(state);
        WorldFlashFrame.submitWorld(state, () -> {
            int ourBlock = LightCoordsUtil.block(e.lightCoords);
            assertTrue(ourBlock > 0);
            e.lightCoords = LightCoordsUtil.pack(ourBlock, 13);
        });
        assertEquals(LightCoordsUtil.pack(0, 13), e.lightCoords);
    }

    @Test void restorePreservesOriginalLowBitsAndLaterSkyChanges() {
        var state = state(); int flags = 0x5a000000;
        int before = flags | LightCoordsUtil.pack(0, 4) | 5;
        var e = entity(before); state.entityRenderStates.add(e);
        blast(); extract(state);
        WorldFlashFrame.submitWorld(state, () -> {
            assertEquals(flags, e.lightCoords & 0xff000000, "raising block light must preserve high bits");
            int ourLowHalf = e.lightCoords & 0xffff;
            e.lightCoords = flags | (LightCoordsUtil.pack(0, 13) & 0xffff0000) | ourLowHalf;
        });
        assertEquals(flags | LightCoordsUtil.pack(0, 13) | 5, e.lightCoords);
    }

    @Test void epochChangeDetectedDuringMainSubmissionRestoresActiveReceivers() {
        var state = state(); var e = entity(0); state.entityRenderStates.add(e);
        blast(); extract(state);
        WorldFlashFrame.submitWorld(state, () -> {
            assertTrue(LightCoordsUtil.block(e.lightCoords) > 0);
            GunTime.generation++;
            assertNull(WorldFlashFrame.current());
            assertEquals(0, e.lightCoords);
        });
        assertEquals(0, e.lightCoords);
    }

    @Test void directClearInNestedMainSubmissionRestoresAllActiveScopes() {
        var state = state(); var e = entity(0); state.entityRenderStates.add(e);
        blast(); extract(state);
        WorldFlashFrame.submitWorld(state, () -> {
            assertTrue(LightCoordsUtil.block(e.lightCoords) > 0);
            WorldFlashFrame.submitWorld(state, () -> {
                assertNotNull(WorldFlashFrame.current());
                NativeMuzzleEffects.clear();
                assertEquals(0, e.lightCoords);
                assertNull(WorldFlashFrame.current());
            });
            assertNull(WorldFlashFrame.current());
            assertEquals(0, e.lightCoords);
        });
        assertEquals(0, e.lightCoords);
    }

    @Test void nestedExcludedPassMayChangeAmbientBeforeTheOuterFrameResumes() {
        var state = state(); var e = entity(LightCoordsUtil.pack(0, 4)); state.entityRenderStates.add(e);
        blast(); extract(state);
        int replacement = LightCoordsUtil.pack(1, 12);
        WorldFlashFrame.submitWorld(state, () -> {
            ScopePipRenderer.pip = true;
            try { WorldFlashFrame.submitWorld(state, () -> e.lightCoords = replacement); }
            finally { ScopePipRenderer.pip = false; }
            assertTrue(LightCoordsUtil.block(e.lightCoords) > 1);
            assertEquals(12, LightCoordsUtil.sky(e.lightCoords));
        });
        assertEquals(replacement, e.lightCoords);
    }

    @Test void invalidationInNestedExcludedPassDoesNotReapplyOuterOverrides() {
        var state = state(); var e = entity(0); state.entityRenderStates.add(e);
        blast(); extract(state);
        WorldFlashFrame.submitWorld(state, () -> {
            assertTrue(LightCoordsUtil.block(e.lightCoords) > 0);
            ScopePipRenderer.pip = true;
            try { WorldFlashFrame.submitWorld(state, NativeMuzzleEffects::clear); }
            finally { ScopePipRenderer.pip = false; }
            assertEquals(0, e.lightCoords);
            assertNull(WorldFlashFrame.current());
        });
        assertEquals(0, e.lightCoords);
    }

    @Test void reentrantClearDuringReceiverCaptureCannotPublishAStaleFrame() {
        var state = state(); var e = entity(0); state.entityRenderStates.add(e);
        blast();
        world.onClip = NativeMuzzleEffects::clear;
        extract(state);
        assertEquals(1, world.clips);
        WorldFlashFrame.submitWorld(state, () -> { assertNull(WorldFlashFrame.current()); assertEquals(0, e.lightCoords); });
    }

    @Test void rackQuadVerticesAndUvsAreFrozenRatherThanRetainingMutableModelVectors() {
        var quad = quad(0);
        model(List.of(quad));
        var state = state(); var rack = rack(false); state.blockEntityRenderStates.add(rack);
        blast(); extract(state);
        quad.position0().x = 100;
        quad.position2().y = 100;
        mc.models.models.model.parts.clear();
        world.forbidReads = true;
        var out = new SubmitNodeCollector();
        WorldFlashFrame.submitWorld(state, () -> submitRack(rack, state, out));
        assertEquals(1, out.draw());
        assertEquals(4, out.lastVertices.size());
        var first = out.lastVertices.get(0);
        var third = out.lastVertices.get(2);
        assertEquals(0f, first.x); assertEquals(1f, third.y);
        assertEquals(.1f, first.u); assertEquals(.2f, first.v);
        assertEquals(.3f, third.u); assertEquals(.4f, third.v);
        assertEquals(LightCoordsUtil.FULL_BRIGHT, first.light);
        assertEquals(1f, first.nz);
    }

    @Test void publishedFrameHasNoWorldOrMutableSamplerField() {
        for (var field : WorldFlashFrame.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            assertNotEquals(ClientLevel.class, field.getType(), field.getName());
            assertNotEquals(WorldFlashFrame.Sampler.class, field.getType(), field.getName());
        }
    }
}
