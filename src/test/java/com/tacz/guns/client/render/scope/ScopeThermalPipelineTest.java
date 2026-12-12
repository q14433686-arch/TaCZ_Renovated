package com.tacz.guns.client.render.scope;

import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Inspects actual Minecraft pipeline definitions; no shader compilation or GPU draw. */
class ScopeThermalPipelineTest {
    private static RenderPipeline pipeline(Class<?> owner, String fieldName) throws Exception {
        Field field = owner.getDeclaredField(fieldName);
        assertTrue(field.trySetAccessible());
        return (RenderPipeline) field.get(null);
    }

    @Test void nativePipelineKeepsTheOriginalCoverageDefinition() throws Exception {
        var nativePipeline = pipeline(ScopeThermalMaterial.class, "COVERAGE");
        assertEquals(Identifier.parse("tacz:core/scope_body"), nativePipeline.getShaders().get(ShaderType.VERTEX));
        assertEquals(Identifier.parse("tacz:core/thermal_coverage"), nativePipeline.getShaders().get(ShaderType.FRAGMENT));
        assertEquals(DepthStencilState.DEFAULT, nativePipeline.getDepthStencilState());
        assertFalse(nativePipeline.getShaderDefines().flags().contains("THERMAL_DEPTH_NUDGE"));
    }

    @Test void experimentalDefinitionsUseTheExpectedBiasAndClipSpecificDefines() throws Exception {
        Class<?> holder = Class.forName(ScopeThermalMaterial.class.getName() + "$Experimental");
        var generic = pipeline(holder, "BIASED");
        var zero = pipeline(holder, "SHIFTED_ZERO");
        var negative = pipeline(holder, "SHIFTED_NEGATIVE");
        for (var candidate : new RenderPipeline[]{generic, zero, negative}) {
            assertEquals(Identifier.parse("tacz:core/thermal_coverage"), candidate.getShaders().get(ShaderType.VERTEX));
            assertEquals(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), true, 2f, 2f),
                    candidate.getDepthStencilState());
            assertTrue(candidate.getShaderDefines().flags().contains("THERMAL_DEPTH_NUDGE"));
            assertFalse(candidate.isCull());
        }
        assertFalse(generic.getShaderDefines().flags().contains("THERMAL_FACE_SHIFT"));
        assertTrue(zero.getShaderDefines().flags().containsAll(Set.of("THERMAL_FACE_SHIFT", "THERMAL_Z_ZERO_TO_ONE")));
        assertTrue(negative.getShaderDefines().flags().contains("THERMAL_FACE_SHIFT"));
        assertFalse(negative.getShaderDefines().flags().contains("THERMAL_Z_ZERO_TO_ONE"));
        assertNotEquals(zero.getLocation(), negative.getLocation());
    }
}
