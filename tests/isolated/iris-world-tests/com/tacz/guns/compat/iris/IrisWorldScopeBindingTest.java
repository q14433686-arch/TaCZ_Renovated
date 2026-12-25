package com.tacz.guns.compat.iris;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.util.TextureViewAndSampler;
import com.tacz.guns.client.render.scope.ScopeMaskRenderer;
import com.tacz.guns.client.render.scope.ScopeMaskTarget;
import net.irisshaders.iris.samplers.ProgramSamplers;
import net.minecraft.client.renderer.texture.TextureHandle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

/** Fake Iris descriptors and GPU views; never calls a real backend. */
class IrisWorldScopeBindingTest {
    public static class Parent {
        private final GpuTextureView whiteView = new GpuTextureView(1, 1);
        public final TextureHandle white = () -> whiteView;
        public TextureHandle getWhitePixel() { return white; }
    }
    public static class Shader {
        private final Parent parent = new Parent();
        private final String name = "hand_cutout";
        private Map<String, Object> drawResources = Map.of();
    }
    private Shader shader;
    private GpuTextureView mask, white;
    private ProgramSamplers samplers;
    private IrisWorldShaderScopeMask.Binding binding;

    @BeforeEach void reset() {
        shader = new Shader();
        white = shader.parent.white.textureView();
        mask = new GpuTextureView(1200, 800);
        ScopeMaskTarget.target = new RenderTarget(mask);
        ScopeMaskRenderer.now = true;
        ScopeMaskRenderer.last = false;
        binding = IrisWorldShaderScopeMask.prepare(shader);
        assertNotNull(binding);
        samplers = new ProgramSamplers();
        samplers.declarations = Set.of(IrisWorldScopeSource.MASK, IrisWorldScopeSource.RETICLE);
        binding.register(samplers);
    }
    private GpuTextureView resolved(String sampler) { return samplers.samplers.get(sampler).texture().get(); }
    private TextureViewAndSampler bound() { return new TextureViewAndSampler(mask); }

    @Test void registersDistinctDrawSamplersAndDefaultsToTheOnePixelSentinel() {
        assertEquals(2, samplers.samplers.size());
        assertNotEquals(samplers.samplers.get(IrisWorldScopeSource.MASK).key(),
                samplers.samplers.get(IrisWorldScopeSource.RETICLE).key());
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        assertSame(white, resolved(IrisWorldScopeSource.RETICLE));
    }

    @Test void resolvesBodyAndReticleFromEachDrawWithoutStateLeak() {
        shader.drawResources = Map.of("ScopeMaskSampler", bound());
        assertSame(mask, resolved(IrisWorldScopeSource.MASK));
        assertSame(white, resolved(IrisWorldScopeSource.RETICLE));
        shader.drawResources = Map.of("ScopeMaskSampler", bound(), "ScopeMaskMode2Sampler", bound());
        assertSame(mask, resolved(IrisWorldScopeSource.MASK));
        assertSame(mask, resolved(IrisWorldScopeSource.RETICLE));
        shader.drawResources = Map.of(); // same finally cleanup contract as the Iris stand-in
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        assertSame(white, resolved(IrisWorldScopeSource.RETICLE));
    }

    @Test void simulatedIrisFilteringDropsStaleBindingsNotDeclaredByTheNextPipeline() {
        // The frontend map accumulates across draws. Fixed Iris 1.12's beforeDraw
        // copies texture entries only when the current source pipeline declares
        // them. This deliberately simulates that filter, not the actual Iris mixin.
        Map<String, Object> frontend = new HashMap<>();
        frontend.put("ScopeMaskSampler", bound());
        frontend.put("ScopeMaskMode2Sampler", bound());
        shader.drawResources = declaredTextures(frontend, Set.of("ScopeMaskSampler", "ScopeMaskMode2Sampler"));
        assertSame(mask, resolved(IrisWorldScopeSource.MASK));
        assertSame(mask, resolved(IrisWorldScopeSource.RETICLE));
        shader.drawResources = declaredTextures(frontend, Set.of("ScopeMaskSampler"));
        assertSame(mask, resolved(IrisWorldScopeSource.MASK));
        assertSame(white, resolved(IrisWorldScopeSource.RETICLE));
        shader.drawResources = declaredTextures(frontend, Set.of());
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        assertSame(white, resolved(IrisWorldScopeSource.RETICLE));
    }

    private static Map<String, Object> declaredTextures(Map<String, Object> frontend, Set<String> declared) {
        var result = new HashMap<String, Object>();
        frontend.forEach((name, value) -> {
            if (!(value instanceof TextureViewAndSampler) || declared.contains(name)) result.put(name, value);
        });
        return result;
    }

    @Test void ignoresMissingOrWrongTypedMarkersAndUnavailableFrames() {
        shader.drawResources = Map.of("ScopeMaskMode2Sampler", bound());
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        shader.drawResources = Map.of("ScopeMaskSampler", bound(), "ScopeMaskMode2Sampler", "wrong");
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        shader.drawResources = Map.of("ScopeMaskSampler", bound());
        ScopeMaskRenderer.now = false;
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        ScopeMaskRenderer.last = true;
        assertSame(mask, resolved(IrisWorldScopeSource.MASK));
    }

    @Test void refusesAStaleBindingRatherThanSubstitutingAnotherTarget() {
        var stale = mask;
        shader.drawResources = Map.of("ScopeMaskSampler", bound());
        stale.closed = true;
        var replacement = new GpuTextureView(1600, 900);
        ScopeMaskTarget.target = new RenderTarget(replacement);
        // A prepared draw still refers to the old view; sampling the replacement
        // would make that draw read resources it never bound.
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        shader.drawResources = Map.of("ScopeMaskSampler", new TextureViewAndSampler(replacement));
        assertSame(replacement, resolved(IrisWorldScopeSource.MASK));
        replacement.closed = true;
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        ScopeMaskTarget.target = null;
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
    }

    @Test void refusesForeignMaskOrInconsistentReticleView() {
        var foreign = new GpuTextureView(1200, 800);
        shader.drawResources = Map.of("ScopeMaskSampler", new TextureViewAndSampler(foreign));
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        shader.drawResources = Map.of("ScopeMaskSampler", bound(), "ScopeMaskMode2Sampler", new TextureViewAndSampler(foreign));
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        assertSame(white, resolved(IrisWorldScopeSource.RETICLE));
    }

    @Test void rejectsClosedUnbindableOrOnePixelMasks() {
        shader.drawResources = Map.of("ScopeMaskSampler", bound());
        mask.texture.closed = true;
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        mask.texture.closed = false; mask.texture.usage = 0;
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        var onePixel = new GpuTextureView(1, 1);
        ScopeMaskTarget.target = new RenderTarget(onePixel);
        shader.drawResources = Map.of("ScopeMaskSampler", new TextureViewAndSampler(onePixel));
        assertSame(white, resolved(IrisWorldScopeSource.MASK));
        var tall = new GpuTextureView(1, 20);
        ScopeMaskTarget.target = new RenderTarget(tall);
        shader.drawResources = Map.of("ScopeMaskSampler", new TextureViewAndSampler(tall));
        assertSame(tall, resolved(IrisWorldScopeSource.MASK));
    }

    @Test void neverTreatsMissingClosedOrNonOnePixelSentinelAsSafe() {
        assertNull(IrisWorldShaderScopeMask.prepare(new Object()));
        shader.parent.white.view = new GpuTextureView(2, 1);
        assertNull(IrisWorldShaderScopeMask.prepare(shader));
        shader.parent.white.view = white;
        white.closed = true;
        assertThrows(IllegalStateException.class, () -> resolved(IrisWorldScopeSource.MASK));
    }

    @Test void missingDescriptorOrPartialRegistrationThrowsBeforeIrisFallback() {
        var missing = new ProgramSamplers();
        missing.declarations = Set.of(IrisWorldScopeSource.MASK);
        assertThrows(IllegalStateException.class, () -> binding.register(missing));
        var partial = new ProgramSamplers();
        partial.declarations = Set.of(IrisWorldScopeSource.MASK, IrisWorldScopeSource.RETICLE);
        partial.reject = IrisWorldScopeSource.RETICLE;
        assertThrows(IllegalStateException.class, () -> binding.register(partial));
        assertTrue(partial.samplers.containsKey(IrisWorldScopeSource.MASK));
        assertFalse(partial.samplers.containsKey(IrisWorldScopeSource.RETICLE));
    }

    @Test void preexistingSamplerCannotBeMistakenForOurBinding() {
        var conflicting = new ProgramSamplers();
        conflicting.declarations = Set.of(IrisWorldScopeSource.MASK, IrisWorldScopeSource.RETICLE);
        conflicting.samplers.put(IrisWorldScopeSource.MASK, samplers.samplers.get(IrisWorldScopeSource.MASK));
        assertThrows(IllegalStateException.class, () -> binding.register(conflicting));
    }
}
