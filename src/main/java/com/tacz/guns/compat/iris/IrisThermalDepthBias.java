package com.tacz.guns.compat.iris;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tacz.guns.GunMod;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GLCapabilities;

/**
 * Scoped legacy OpenGL replay state. The existing slope-scaled offset can reduce
 * depth disagreement but can also admit fragments behind a close occluder; it
 * has not been validated as an occlusion-safe thermal fix. No equivalent offset
 * is applied on non-OpenGL backends.
 */
public final class IrisThermalDepthBias implements AutoCloseable {
    private static final ThreadLocal<IrisThermalDepthBias> ACTIVE = new ThreadLocal<>();
    private final IrisThermalDepthBias previous;
    private final GLCapabilities capabilities;
    private final Thread owner;
    private final boolean enabled;
    private final float factor, units;
    private boolean closed;

    private IrisThermalDepthBias(GLCapabilities capabilities) {
        this.capabilities = capabilities;
        this.owner = Thread.currentThread();
        enabled = GL11.glIsEnabled(GL11.GL_POLYGON_OFFSET_FILL);
        factor = GL11.glGetFloat(GL11.GL_POLYGON_OFFSET_FACTOR);
        units = GL11.glGetFloat(GL11.GL_POLYGON_OFFSET_UNITS);
        previous = ACTIVE.get();
        ACTIVE.set(this);
    }

    public static IrisThermalDepthBias begin() {
        if (!IrisCompat.isUsingRenderPack()) return null;
        GLCapabilities capabilities = currentGlCapabilities();
        return capabilities == null ? null : new IrisThermalDepthBias(capabilities);
    }

    /**
     * Never issue GL11 calls merely because a pack is enabled: Iris 1.12 can use
     * Vulkan, where there may be no GL context and a native call can abort the VM.
     * Unknown/uninitialized backends fail closed. Do not cache this result: the
     * device might not be ready yet, and LWJGL capabilities are thread-local.
     */
    @Nullable
    private static GLCapabilities currentGlCapabilities() {
        try {
            String backend = RenderSystem.getDevice().getDeviceInfo().backendName();
            return "OpenGL".equalsIgnoreCase(backend) ? GL.getCapabilities() : null;
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    /** After pipeline binding, which otherwise resets polygon offset on each draw. */
    public static void apply() {
        IrisThermalDepthBias current = ACTIVE.get();
        if (current != null && currentGlCapabilities() == current.capabilities) {
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(2f, 2f);
        }
    }

    @Override
    public void close() {
        if (Thread.currentThread() != owner) {
            throw new IllegalStateException("Thermal replay must close on its owning thread");
        }
        if (closed) return;
        if (ACTIVE.get() != this) {
            throw new IllegalStateException("Thermal replay scopes must close in reverse order");
        }
        closed = true;
        if (previous == null) ACTIVE.remove();
        else ACTIVE.set(previous);
        // Capabilities are only a thread-local guard, not a proof that the native
        // context stayed current. If they disappear/change, do not issue raw GL calls.
        if (currentGlCapabilities() != capabilities) {
            GunMod.LOGGER.warn("[TACZ Scope] GL context changed during thermal replay; polygon offset could not be restored.");
            return;
        }
        GL11.glPolygonOffset(factor, units);
        if (enabled) GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        else GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
    }
}
