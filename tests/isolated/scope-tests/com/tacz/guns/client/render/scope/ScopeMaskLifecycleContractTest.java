package com.tacz.guns.client.render.scope;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

/** Real target/handle lifecycle against in-memory textures, not an MC or GPU renderer. */
class ScopeMaskLifecycleContractTest {
    private final Minecraft mc = Minecraft.getInstance();

    @BeforeEach
    void reset() throws Exception {
        ScopeMaskTarget.close();
        resetField(ScopeMaskTarget.class, "failed", false);
        resetField(ScopeMaskTextureHandle.class, "instance", null);
        resetField(ScopeMaskTextureHandle.class, "registered", false);
        mc.getTextureManager().reset();
        mc.getWindow().width = 800;
        mc.getWindow().height = 600;
        TextureTarget.allocations = 0;
        TextureTarget.failNext = false;
        TextureTarget.lastCreated = null;
        RenderSystem.clears = 0;
        RenderSystem.failNextClear = false;
    }

    private static void resetField(Class<?> owner, String name, Object value) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(null, value);
    }

    private GpuTextureView preparedSnapshot() {
        // RenderSetup.prepareTextures stores the view itself, not the mutable wrapper.
        return mc.getTextureManager().getTexture(ScopeMaskTextureHandle.ID).getTextureView();
    }

    @Test
    void frameStartDoesNotAllocateBeforeTheScopeNeedsAMask() {
        assertFalse(ScopeMaskTarget.beginFrame());
        assertNull(ScopeMaskTarget.current());
        assertFalse(ScopeMaskTextureHandle.syncToMaskTarget());
        assertEquals(0, TextureTarget.allocations);
        assertEquals(0, RenderSystem.clears);
        assertEquals(0, mc.getTextureManager().registrations);
    }

    @Test
    void preparesAndRetargetsBeforeTheNextFramesSnapshot() {
        TextureTarget first = ScopeMaskTarget.getOrCreate();
        assertNotNull(first.getColorTexture().clearColor);
        assertEquals(0f, first.getColorTexture().clearColor.x);
        assertEquals(0f, first.getColorTexture().clearColor.y);
        assertEquals(0f, first.getColorTexture().clearColor.z);
        assertEquals(1f, first.getColorTexture().clearColor.w);
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        GpuTextureView prepared = preparedSnapshot();
        assertSame(first.getColorTextureView(), prepared);
        assertTrue(ScopeMaskTarget.beginFrame());

        // A resize after prepare cannot close the already-snapshotted view in this frame.
        mc.getWindow().width = 1200;
        mc.getWindow().height = 900;
        assertSame(first, ScopeMaskTarget.getOrCreate());
        assertFalse(prepared.closed);
        assertSame(prepared, preparedSnapshot());
        assertEquals(1, TextureTarget.allocations);

        assertFalse(ScopeMaskTarget.beginFrame(), "the previous mask pixels do not survive replacement");
        TextureTarget second = ScopeMaskTarget.getOrCreate();
        assertNotSame(first, second);
        assertEquals(1200, second.width);
        assertEquals(900, second.height);
        assertTrue(prepared.closed);
        assertFalse(second.getColorTextureView().closed);
        assertNotNull(second.getColorTexture().clearColor);
        assertEquals(2, RenderSystem.clears);
        assertSame(second.getColorTextureView(), preparedSnapshot());
        assertEquals(1, mc.getTextureManager().registrations);
        assertTrue(ScopeMaskTarget.beginFrame());
    }

    @Test
    void multipleMidFrameResizesAllocateOnlyForTheFinalSizeAtFrameStart() {
        TextureTarget first = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        GpuTextureView snapshot = preparedSnapshot();
        mc.getWindow().width = 900;
        assertSame(first, ScopeMaskTarget.getOrCreate());
        mc.getWindow().width = 1600;
        mc.getWindow().height = 1000;
        assertSame(first, ScopeMaskTarget.getOrCreate());
        assertFalse(snapshot.closed);
        ScopeMaskTarget.beginFrame();
        assertEquals(2, TextureTarget.allocations);
        assertEquals(1600, ScopeMaskTarget.getOrCreate().width);
        assertEquals(1000, ScopeMaskTarget.getOrCreate().height);
    }

    @Test
    void failedRebuildDisablesNewMaskSelections() {
        TextureTarget first = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        GpuTextureView prior = first.getColorTextureView();
        mc.getWindow().width++;
        TextureTarget.failNext = true;
        assertFalse(ScopeMaskTarget.beginFrame());
        // A previous snapshot or the registered wrapper can still refer to this view.
        assertFalse(prior.closed);
        assertSame(prior, preparedSnapshot());
        assertFalse(ScopeMaskTarget.isAvailable());
        assertNull(ScopeMaskTarget.current());
        assertFalse(ScopeMaskTextureHandle.syncToMaskTarget());
        assertNull(ScopeMaskTarget.getOrCreate());
        assertFalse(ScopeMaskTarget.beginFrame());
    }

    @Test
    void clearFailureDiscardsTheReplacementButKeepsTheRegisteredViewAlive() {
        TextureTarget first = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        GpuTextureView prior = preparedSnapshot();
        mc.getWindow().width++;
        RenderSystem.failNextClear = true;
        assertFalse(ScopeMaskTarget.beginFrame());
        TextureTarget rejected = TextureTarget.lastCreated;
        assertNotSame(first, rejected);
        assertNull(rejected.getColorTextureView(), "failed replacement was destroyed");
        assertFalse(prior.closed);
        assertSame(prior, preparedSnapshot());
        assertFalse(ScopeMaskTarget.isAvailable());
        assertNull(ScopeMaskTarget.current());
        assertFalse(ScopeMaskTextureHandle.syncToMaskTarget());
    }

    @Test
    void failedOldTargetRetirementDoesNotDestroyTheNewRegisteredView() {
        TextureTarget first = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        first.failDestroy = true;
        mc.getWindow().width++;
        assertFalse(ScopeMaskTarget.beginFrame());
        TextureTarget next = ScopeMaskTarget.getOrCreate();
        assertNotSame(first, next);
        assertTrue(ScopeMaskTarget.isAvailable());
        assertNotNull(next.getColorTexture().clearColor);
        assertFalse(next.getColorTextureView().closed);
        assertSame(next.getColorTextureView(), preparedSnapshot());
        // Fixture cleanup: the real failed release is logged and may leak resources.
        first.failDestroy = false;
        first.destroyBuffers();
    }

    @Test
    void wrapperDoesNotOwnTheTargetAndRegistrationIsIdempotent() {
        TextureTarget target = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        var texture = mc.getTextureManager().getTexture(ScopeMaskTextureHandle.ID);
        texture.close();
        assertFalse(target.getColorTextureView().closed);
        assertEquals(1, mc.getTextureManager().registrations);
    }

    @Test
    void recreationAfterExplicitCloseRetargetsTheExistingWrapper() {
        TextureTarget first = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        GpuTextureView oldView = preparedSnapshot();
        ScopeMaskTarget.close();
        assertTrue(oldView.closed);
        TextureTarget next = ScopeMaskTarget.getOrCreate();
        assertNotSame(first, next);
        assertSame(next.getColorTextureView(), preparedSnapshot());
        assertEquals(1, mc.getTextureManager().registrations);
    }
}
