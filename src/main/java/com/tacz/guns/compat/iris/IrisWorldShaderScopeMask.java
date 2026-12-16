package com.tacz.guns.compat.iris;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.tacz.guns.GunMod;
import com.tacz.guns.client.render.scope.ScopeMaskRenderer;
import com.tacz.guns.client.render.scope.ScopeMaskTarget;
import net.minecraft.client.renderer.texture.AbstractTexture;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Per-shader, per-draw bindings for Iris 1.12's backend-neutral WorldShader.
 * Iris itself sets {@code ExtendedShader.drawResources} before binding and clears
 * it in a finally block; this bridge reads that field rather than keeping another
 * HEAD/RETURN global that could leak on exceptions or across shader instances.
 */
public final class IrisWorldShaderScopeMask {
    private static final String DRAW_MASK = "ScopeMaskSampler";
    private static final String DRAW_RETICLE = "ScopeMaskMode2Sampler";
    private static boolean loggedUnavailable;
    private static boolean loggedRegistration;

    private IrisWorldShaderScopeMask() {}

    public static String programName(Object shader) {
        try {
            Object value = field(shader, "name").get(shader);
            return value instanceof String name ? name : null;
        } catch (ReflectiveOperationException | RuntimeException failure) {
            unavailable(failure);
            return null;
        }
    }

    /** Resolve every required API and verify the sentinel before changing shader source. */
    public static Binding prepare(Object shader) {
        try {
            Field resources = field(shader, "drawResources");
            if (!Map.class.isAssignableFrom(resources.getType())) throw new NoSuchFieldException("drawResources is not a Map");
            Object parent = field(shader, "parent").get(shader);
            Object pixel = parent.getClass().getMethod("getWhitePixel").invoke(parent);
            if (!(pixel instanceof AbstractTexture white) || !sentinel(white.getTextureView())) {
                throw new IllegalStateException("Iris white pixel is not a live 1x1 sampled texture");
            }
            ClassLoader loader = shader.getClass().getClassLoader();
            Class<?> bindingClass = Class.forName("net.irisshaders.iris.gl.sampler.SamplerHolder$TextureBinding", false, loader);
            Class<?> samplerClass = Class.forName("net.irisshaders.iris.gl.sampler.GlSampler", true, loader);
            Class<?> programClass = Class.forName("net.irisshaders.iris.samplers.ProgramSamplers", false, loader);
            Constructor<?> constructor = bindingClass.getConstructor(Object.class, Supplier.class, Supplier.class);
            Object nearest = samplerClass.getField("NEAREST").get(null);
            if (nearest == null) throw new IllegalStateException("Iris NEAREST sampler is null");
            Method has = programClass.getMethod("hasSampler", String.class);
            Method get = programClass.getMethod("getSamplers");
            Method add = programClass.getMethod("addDrawTextureSampler", bindingClass, boolean.class, String[].class);
            return new Binding(shader, resources, white, programClass, constructor, nearest, has, get, add);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            unavailable(failure);
            return null;
        }
    }

    private static Field field(Object object, String name) throws ReflectiveOperationException {
        Field field = object.getClass().getDeclaredField(name);
        if (!field.trySetAccessible()) throw new IllegalAccessException("Cannot read Iris field " + name);
        return field;
    }

    private static void unavailable(Throwable failure) {
        if (!loggedUnavailable) {
            loggedUnavailable = true;
            GunMod.LOGGER.warn("[TACZ Iris] WorldShader scope bridge unavailable; leaving the shader source unmodified.", failure);
        }
    }

    private static boolean usable(GpuTextureView view) {
        try {
            return view != null && !view.isClosed() && !view.texture().isClosed()
                    && (view.texture().usage() & GpuTexture.USAGE_TEXTURE_BINDING) != 0
                    && view.getWidth(0) > 0 && view.getHeight(0) > 0;
        } catch (RuntimeException failure) {
            return false;
        }
    }

    private static boolean sentinel(GpuTextureView view) {
        return usable(view) && view.getWidth(0) == 1 && view.getHeight(0) == 1;
    }

    public static final class Binding {
        private final Object shader;
        private final Field resources;
        private final AbstractTexture white;
        private final Class<?> programClass;
        private final Constructor<?> constructor;
        private final Object nearest;
        private final Method has, get, add;

        private Binding(Object shader, Field resources, AbstractTexture white, Class<?> programClass,
                        Constructor<?> constructor, Object nearest, Method has, Method get, Method add) {
            this.shader = shader;
            this.resources = resources;
            this.white = white;
            this.programClass = programClass;
            this.constructor = constructor;
            this.nearest = nearest;
            this.has = has;
            this.get = get;
            this.add = add;
        }

        /**
         * Must run immediately before Iris finish(), once per variant. If registration
         * fails, throw instead of letting Iris bind a missing sampler to albedo: that
         * fallback could silently discard unrelated world geometry. Iris owns cleanup.
         */
        public void register(Object samplers) {
            try {
                if (!programClass.isInstance(samplers)
                        || !Boolean.TRUE.equals(has.invoke(samplers, IrisWorldScopeSource.MASK))
                        || !Boolean.TRUE.equals(has.invoke(samplers, IrisWorldScopeSource.RETICLE))) {
                    throw new IllegalStateException("WorldShader scope sampler declarations are incomplete");
                }
                Object existing = get.invoke(samplers);
                if (!(existing instanceof Map<?, ?> map) || map.containsKey(IrisWorldScopeSource.MASK)
                        || map.containsKey(IrisWorldScopeSource.RETICLE)) {
                    throw new IllegalStateException("WorldShader scope sampler name already registered");
                }
                registerOne(samplers, IrisWorldScopeSource.MASK, "tacz/scope112/mask", false);
                registerOne(samplers, IrisWorldScopeSource.RETICLE, "tacz/scope112/reticle", true);
                Object after = get.invoke(samplers);
                if (!(after instanceof Map<?, ?> registered) || !registered.containsKey(IrisWorldScopeSource.MASK)
                        || !registered.containsKey(IrisWorldScopeSource.RETICLE)) {
                    throw new IllegalStateException("WorldShader scope samplers did not register");
                }
                if (!loggedRegistration) {
                    loggedRegistration = true;
                    GunMod.LOGGER.info("[TACZ Iris] WorldShader scope samplers registered as per-draw bindings.");
                }
            } catch (ReflectiveOperationException | RuntimeException failure) {
                throw new IllegalStateException("Cannot register Iris WorldShader scope samplers; refusing the albedo fallback", failure);
            }
        }

        private void registerOne(Object samplers, String name, String key, boolean reticle) throws ReflectiveOperationException {
            Supplier<GpuTextureView> texture = () -> view(reticle);
            Supplier<Object> state = () -> nearest;
            Object binding = constructor.newInstance(key, texture, state);
            if (!Boolean.TRUE.equals(add.invoke(samplers, binding, false, new String[]{name}))) {
                throw new IllegalStateException("Iris rejected sampler " + name);
            }
        }

        private GpuTextureView view(boolean reticle) {
            GpuTextureView mask = boundMask(reticle);
            if (mask != null) return mask;
            GpuTextureView pixel = white.getTextureView();
            if (!sentinel(pixel)) throw new IllegalStateException("Iris WorldShader scope sentinel was closed or changed size");
            return pixel;
        }

        private GpuTextureView boundMask(boolean reticle) {
            try {
                if (!ScopeMaskRenderer.hasMaskThisFrame() && !ScopeMaskRenderer.hadMaskLastFrame()) return null;
                Object value = resources.get(shader);
                if (!(value instanceof Map<?, ?> map)) return null;
                // 26.2 has no compile-time TextureViewAndSampler type in this package; probe
                // by simple name (same approach as IrisScopeMaskState) and read view() reflectively.
                Object boundHolder = map.get(DRAW_MASK);
                if (boundHolder == null
                        || !boundHolder.getClass().getSimpleName().contains("TextureViewAndSampler")) return null;
                GpuTextureView mask;
                try {
                    Object view = boundHolder.getClass().getMethod("view").invoke(boundHolder);
                    if (!(view instanceof GpuTextureView resolved)) return null;
                    mask = resolved;
                } catch (ReflectiveOperationException | RuntimeException failure) {
                    unavailable(failure);
                    return null;
                }
                if (!usable(mask) || sentinel(mask)) return null;
                if (map.containsKey(DRAW_RETICLE)) {
                    Object markerHolder = map.get(DRAW_RETICLE);
                    if (markerHolder == null
                            || !markerHolder.getClass().getSimpleName().contains("TextureViewAndSampler")) return null;
                    try {
                        if (markerHolder.getClass().getMethod("view").invoke(markerHolder) != mask) return null;
                    } catch (ReflectiveOperationException | RuntimeException failure) {
                        unavailable(failure);
                        return null;
                    }
                } else if (reticle) {
                    return null;
                }
                RenderTarget target = ScopeMaskTarget.current();
                // Prepared draws retain the view bound when they were prepared. Do
                // not substitute a later target after resize/re-registration: that
                // draw did not bind it and could sample unrelated frame contents.
                return target != null && target.getColorTextureView() == mask ? mask : null;
            } catch (IllegalAccessException | RuntimeException failure) {
                return null;
            }
        }
    }
}
