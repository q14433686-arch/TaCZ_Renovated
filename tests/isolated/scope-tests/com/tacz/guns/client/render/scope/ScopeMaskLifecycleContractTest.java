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
        mc.getTextureManager().reset();
        mc.getWindow().width = 800;
        mc.getWindow().height = 600;
        TextureTarget.allocations = 0;
        TextureTarget.failNext = false;
        TextureTarget.failAfterTextureAllocation = false;
        TextureTarget.omitNextView = false;
        TextureTarget.throwOnNextViewRead = 0;
        TextureTarget.lastPartiallyAllocatedTexture = null;
        TextureTarget.lastCreated = null;
        RenderSystem.clears = 0;
        RenderSystem.failNextClear = false;
        RenderSystem.activeRenderPass = false;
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

    @Test
    void externalReleaseAndMissingLookupCanBeRepairedWithoutClosingTheBorrowedView() {
        TextureTarget target = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        var manager = mc.getTextureManager();
        var wrapper = manager.getTexture(ScopeMaskTextureHandle.ID);
        var view = wrapper.getTextureView();
        manager.release(ScopeMaskTextureHandle.ID);
        assertFalse(view.closed, "the wrapper borrows the target's view");
        // MC's missing lookup registers a different, initialized SimpleTexture.
        var fallback = manager.getTexture(ScopeMaskTextureHandle.ID);
        var fallbackView = fallback.getTextureView();
        assertNotSame(wrapper, fallback);
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        assertSame(wrapper, manager.getTexture(ScopeMaskTextureHandle.ID));
        assertSame(target.getColorTextureView(), preparedSnapshot());
        assertTrue(fallbackView.closed, "register closes the replaced fallback");
        assertFalse(view.closed);
    }

    @Test
    void firstRegistrationFailureBeforePutCanBeRetried() {
        TextureTarget target = ScopeMaskTarget.getOrCreate();
        var manager = mc.getTextureManager();
        manager.failBeforeRegistration = true;
        assertFalse(ScopeMaskTextureHandle.syncToMaskTarget());
        assertFalse(target.getColorTextureView().closed);
        var fallback = manager.getTexture(ScopeMaskTextureHandle.ID);
        var fallbackView = fallback.getTextureView();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        assertSame(target.getColorTextureView(), preparedSnapshot());
        assertTrue(fallbackView.closed);
    }

    @Test
    void registrationFailureAfterPutIsRetriedWithoutClosingTheTarget() {
        TextureTarget target = ScopeMaskTarget.getOrCreate();
        var manager = mc.getTextureManager();
        manager.failAfterRegistration = true;
        assertFalse(ScopeMaskTextureHandle.syncToMaskTarget());
        assertSame(target.getColorTextureView(), preparedSnapshot());
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        assertSame(target.getColorTextureView(), preparedSnapshot());
        assertFalse(target.getColorTextureView().closed);
    }

    @Test
    void replacementCapturesAValidatedViewBeforePublishingIt() {
        TextureTarget first = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        var previous = preparedSnapshot();
        mc.getWindow().width++;
        // A second getter call during publication fails in this instrumented fixture.
        TextureTarget.throwOnNextViewRead = 2;
        assertDoesNotThrow(ScopeMaskTarget::beginFrame);
        assertNotSame(first, ScopeMaskTarget.current());
        assertTrue(previous.closed);
        // Use the wrapper; querying the instrumented target again is intentionally unsafe.
        assertFalse(preparedSnapshot().closed);
    }

    @Test
    void missingReplacementViewDisablesSelectionAndLeavesOldViewAlive() {
        TextureTarget first = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        var old = preparedSnapshot();
        mc.getWindow().width++;
        TextureTarget.omitNextView = true;
        assertFalse(ScopeMaskTarget.beginFrame());
        assertFalse(old.closed);
        assertSame(old, preparedSnapshot());
        assertFalse(ScopeMaskTarget.isAvailable());
        assertNotSame(first, TextureTarget.lastCreated);
        assertNull(TextureTarget.lastCreated.getColorTexture());
    }

    @Test
    void firstCreationInsideAnActivePassFailsClosedAndCleansCompletedTarget() {
        RenderSystem.activeRenderPass = true;
        assertNull(ScopeMaskTarget.getOrCreate());
        assertFalse(ScopeMaskTarget.isAvailable());
        assertNull(TextureTarget.lastCreated.getColorTexture());
        assertNull(TextureTarget.lastCreated.getColorTextureView());
        assertEquals(0, RenderSystem.clears);
        RenderSystem.activeRenderPass = false;
        assertNull(ScopeMaskTarget.getOrCreate(), "the failure latch prevents repeated render errors");
    }

    @Test
    void lostTargetViewCannotBeReportedAsAUsableRegisteredMask() {
        TextureTarget target = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        GpuTextureView old = preparedSnapshot();
        // Simulate an unexpected external destruction of the publicly exposed target.
        target.destroyBuffers();
        assertTrue(old.closed);
        assertFalse(ScopeMaskTextureHandle.syncToMaskTarget(),
                "do not select new clipped draws when the target no longer has a view");
    }

    @Test
    void constructorFailureAfterPartialAllocationDocumentsUnrecoverableFixtureResource() {
        // Java does not assign 'next' when a constructor throws. A real texture allocated
        // before a failing view creation could therefore leak; this is an observed limitation,
        // not a passing claim about GPU cleanup or a substitute for an integration test.
        TextureTarget.failAfterTextureAllocation = true;
        assertNull(ScopeMaskTarget.getOrCreate());
        assertFalse(ScopeMaskTarget.isAvailable());
        assertNotNull(TextureTarget.lastPartiallyAllocatedTexture);
        assertFalse(TextureTarget.lastPartiallyAllocatedTexture.closed);
        TextureTarget.lastPartiallyAllocatedTexture.close(); // fixture cleanup only
    }
}
