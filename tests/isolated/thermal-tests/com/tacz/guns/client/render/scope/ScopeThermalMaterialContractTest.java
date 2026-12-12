package com.tacz.guns.client.render.scope;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.tacz.guns.GunMod;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.config.client.RenderConfig;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises the entire production material selector with in-memory API stand-ins, not a GPU. */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ScopeThermalMaterialContractTest {
    private static final Identifier A = Identifier.parse("test:texture_a"), B = Identifier.parse("test:texture_b");

    @BeforeEach void reset() {
        ScopeThermalMaterial.clear();
        RenderConfig.SCOPE_THERMAL_EXPERIMENTAL_DEPTH_COMPENSATION.value = false;
        IrisCompat.pack = false;
        IrisCompat.queries = 0;
        RenderSystem.zeroToOne = true;
        RenderSystem.unavailable = false;
        RenderSystem.queries = 0;
        GunMod.LOGGER.warnings.clear();
    }

    private static EntityRenderState state(EntityType<?> type) {
        var state = new EntityRenderState();
        state.entityType = type;
        return state;
    }

    private static ModelFeatureRenderer.Submit<?> model(Object state, Map<String, Object> textures) {
        var setup = new RenderSetup(null, textures);
        var type = RenderType.create("input", setup);
        return new ModelFeatureRenderer.Submit<>(type, new Object(), new Object(), state,
                17, 23, 42, new Object(), new Object());
    }

    private static ModelFeatureRenderer.Submit<?> textured(Object state, Identifier texture) {
        return model(state, Map.of("Sampler0", new RenderSetup.Binding(texture)));
    }

    private static RenderPipeline pipeline(ModelFeatureRenderer.Submit<?> model) {
        return ScopeThermalMaterial.coverage(model).renderType().setup.pipeline;
    }

    private static void enablePack() {
        RenderConfig.SCOPE_THERMAL_EXPERIMENTAL_DEPTH_COMPENSATION.value = true;
        IrisCompat.pack = true;
    }

    @Test @Order(1) void defaultOffLeavesTheNativeDefinitionAndDoesNotCreateExperimentalPipelines() {
        IrisCompat.pack = true;
        var pipeline = pipeline(textured(state(EntityTypes.SLIME), A));
        assertEquals("tacz:pipeline/thermal_coverage", pipeline.location.toString());
        assertEquals("tacz:core/scope_body", pipeline.vertex.toString());
        assertEquals(DepthStencilState.DEFAULT, pipeline.depth);
        assertFalse(pipeline.defines.contains("THERMAL_DEPTH_NUDGE"));
        assertEquals(0, IrisCompat.queries, "disabled path must not query pack state");
        assertEquals(0, RenderSystem.queries);
        assertEquals(java.util.List.of("tacz:pipeline/thermal_coverage"), RenderPipeline.built);
    }

    @Test @Order(2) void enabledWithoutAPackStillUsesNativeForSlimeAndOtherEntities() {
        RenderConfig.SCOPE_THERMAL_EXPERIMENTAL_DEPTH_COMPENSATION.value = true;
        assertEquals("tacz:core/scope_body", pipeline(textured(state(EntityTypes.SLIME), A)).vertex.toString());
        assertEquals("tacz:core/scope_body", pipeline(textured(state(EntityTypes.OTHER), A)).vertex.toString());
        assertEquals(0, RenderSystem.queries);
        assertEquals(1, RenderPipeline.built.size());
    }

    @Test @Order(3) void genericPackPipelineCarriesTheSisterNudgeAndBothBiasFactors() {
        enablePack();
        var pipeline = pipeline(textured(state(EntityTypes.OTHER), A));
        assertEquals("tacz:pipeline/thermal_coverage_biased", pipeline.location.toString());
        assertEquals("tacz:core/thermal_coverage", pipeline.vertex.toString());
        assertEquals("tacz:core/thermal_coverage", pipeline.fragment.toString());
        assertEquals(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), true, 2f, 2f), pipeline.depth);
        assertEquals(Set.of("EMISSIVE", "NO_OVERLAY", "NO_CARDINAL_LIGHTING", "THERMAL_DEPTH_NUDGE"), pipeline.defines);
        assertFalse(pipeline.cull);
        assertEquals(0, RenderSystem.queries, "generic entities do not need clip-range lookup");
    }

    @Test @Order(4) void slimeAndChickenUseTheZeroToOneFaceShiftWhenRequested() {
        enablePack();
        var slime = ScopeThermalMaterial.coverage(textured(state(EntityTypes.SLIME), A));
        var chicken = ScopeThermalMaterial.coverage(textured(state(EntityTypes.CHICKEN), A));
        var pipeline = slime.renderType().setup.pipeline;
        assertSame(slime.renderType(), chicken.renderType());
        assertEquals("tacz:pipeline/thermal_coverage_shifted_zero", pipeline.location.toString());
        assertTrue(pipeline.defines.containsAll(Set.of("THERMAL_DEPTH_NUDGE", "THERMAL_FACE_SHIFT", "THERMAL_Z_ZERO_TO_ONE")));
        assertEquals(2f, pipeline.depth.depthBiasScaleFactor());
        assertEquals(2f, pipeline.depth.depthBiasConstant());
        assertEquals(2, RenderSystem.queries);
    }

    @Test @Order(5) void oppositeClipConventionsAndGenericModelsNeverShareTheWrongType() {
        enablePack();
        var slime = textured(state(EntityTypes.SLIME), A);
        var zero = ScopeThermalMaterial.coverage(slime).renderType();
        RenderSystem.zeroToOne = false;
        var negative = ScopeThermalMaterial.coverage(slime).renderType();
        var generic = ScopeThermalMaterial.coverage(textured(state(EntityTypes.OTHER), A)).renderType();
        assertNotSame(zero, negative);
        assertNotSame(negative, generic);
        assertEquals("tacz:pipeline/thermal_coverage_shifted_negative", negative.setup.pipeline.location.toString());
        assertTrue(negative.setup.pipeline.defines.contains("THERMAL_FACE_SHIFT"));
        assertFalse(negative.setup.pipeline.defines.contains("THERMAL_Z_ZERO_TO_ONE"));
        RenderSystem.zeroToOne = true;
        assertSame(zero, ScopeThermalMaterial.coverage(slime).renderType());
    }

    @Test @Order(6) void togglingTheOptionAndPackSelectsTheCorrectCachedTypeOnTheNextSubmit() {
        var model = textured(state(EntityTypes.SLIME), A);
        var before = ScopeThermalMaterial.coverage(model).renderType();
        enablePack();
        var experimental = ScopeThermalMaterial.coverage(model).renderType();
        assertNotSame(before, experimental);
        RenderConfig.SCOPE_THERMAL_EXPERIMENTAL_DEPTH_COMPENSATION.value = false;
        assertSame(before, ScopeThermalMaterial.coverage(model).renderType());
        RenderConfig.SCOPE_THERMAL_EXPERIMENTAL_DEPTH_COMPENSATION.value = true;
        IrisCompat.pack = false;
        assertSame(before, ScopeThermalMaterial.coverage(model).renderType());
        IrisCompat.pack = true;
        assertSame(experimental, ScopeThermalMaterial.coverage(model).renderType());
    }

    @Test @Order(7) void cacheSeparatesTexturesEvenForTheSameVariant() {
        enablePack();
        var a1 = ScopeThermalMaterial.coverage(textured(state(EntityTypes.OTHER), A)).renderType();
        var a2 = ScopeThermalMaterial.coverage(textured(state(EntityTypes.OTHER), A)).renderType();
        var b = ScopeThermalMaterial.coverage(textured(state(EntityTypes.OTHER), B)).renderType();
        assertSame(a1, a2);
        assertNotSame(a1, b);
        assertEquals(new RenderSetup.Binding(A), a1.setup.tacz$thermalTextures().get("Sampler0"));
        assertEquals(new RenderSetup.Binding(B), b.setup.tacz$thermalTextures().get("Sampler0"));
    }

    @Test @Order(8) void missingOrNonstandardSamplerReturnsTheOriginalSubmitBeforeAnySelection() {
        enablePack();
        var missing = model(state(EntityTypes.SLIME), Map.of());
        var incompatible = model(state(EntityTypes.SLIME), Map.of("Sampler0", new Object()));
        assertSame(missing, ScopeThermalMaterial.coverage(missing));
        assertSame(incompatible, ScopeThermalMaterial.coverage(incompatible));
        assertEquals(0, IrisCompat.queries);
        assertEquals(0, RenderSystem.queries);
    }

    @Test @Order(9) void replacingTheMaterialPreservesTheOriginalSubmissionFields() {
        enablePack();
        var original = textured(state(EntityTypes.OTHER), A);
        var replay = ScopeThermalMaterial.coverage(original);
        assertNotSame(original, replay);
        assertNotSame(original.renderType(), replay.renderType());
        assertSame(original.pose(), replay.pose());
        assertSame(original.model(), replay.model());
        assertSame(original.state(), replay.state());
        assertEquals(original.lightCoords(), replay.lightCoords());
        assertEquals(original.overlayCoords(), replay.overlayCoords());
        assertEquals(original.tintedColor(), replay.tintedColor());
        assertSame(original.uvMapping(), replay.uvMapping());
        assertSame(original.sheetedDecalPose(), replay.sheetedDecalPose());
    }

    @Test @Order(10) void unknownClipRangeUsesExistingPathAndRetriesInsteadOfGuessing() {
        enablePack();
        RenderSystem.unavailable = true;
        var slime = textured(state(EntityTypes.SLIME), A);
        assertEquals("tacz:core/scope_body", pipeline(slime).vertex.toString());
        assertTrue(GunMod.LOGGER.warnings.stream().anyMatch(s -> s.contains("Cannot determine the thermal clip range")));
        assertEquals("tacz:pipeline/thermal_coverage_biased", pipeline(textured(state(EntityTypes.OTHER), A)).location.toString());
        RenderSystem.unavailable = false;
        RenderSystem.zeroToOne = false;
        assertEquals("tacz:pipeline/thermal_coverage_shifted_negative", pipeline(slime).location.toString());
    }

    @Test @Order(11) void clearingTypesDropsMaterialCacheWithoutRebuildingPipelineDefinitions() {
        enablePack();
        var model = textured(state(EntityTypes.SLIME), A);
        var first = ScopeThermalMaterial.coverage(model).renderType();
        int definitions = RenderPipeline.built.size();
        ScopeThermalMaterial.clear();
        var second = ScopeThermalMaterial.coverage(model).renderType();
        assertNotSame(first, second);
        assertSame(first.setup.pipeline, second.setup.pipeline);
        assertEquals(definitions, RenderPipeline.built.size());
    }

    @Test @Order(12) void activatingAnExperimentalMaterialEmitsAnOcclusionWarningOnlyOnce() throws Exception {
        Field field = ScopeThermalMaterial.class.getDeclaredField("loggedExperimental");
        field.setAccessible(true);
        field.setBoolean(null, false);
        enablePack();
        pipeline(textured(state(EntityTypes.OTHER), A));
        pipeline(textured(state(EntityTypes.CHICKEN), A));
        assertEquals(1, GunMod.LOGGER.warnings.size());
        assertTrue(GunMod.LOGGER.warnings.getFirst().contains("through occluders"));
    }

    @Test @Order(13) void nonEntityAndNullModelStatesUseGenericPackCompensation() {
        enablePack();
        assertEquals("tacz:pipeline/thermal_coverage_biased", pipeline(textured("other state", A)).location.toString());
        assertEquals("tacz:pipeline/thermal_coverage_biased", pipeline(textured(null, A)).location.toString());
        assertEquals(0, RenderSystem.queries);
    }
}
