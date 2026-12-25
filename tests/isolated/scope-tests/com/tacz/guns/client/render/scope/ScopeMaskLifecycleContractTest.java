package com.tacz.guns.client.render.scope;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

/** Real target/handle lifecycle against in-memory textures, not an MC or GPU renderer.
 * 26.4 moved borrowed sampler views out of TextureManager's owning registry. */
class ScopeMaskLifecycleContractTest {
    private final Minecraft mc = Minecraft.getInstance();

    @BeforeEach
    void reset() throws Exception {
        ScopeMaskTarget.close();
        resetField(ScopeMaskTarget.class, "failed", false);
        Field instance = ScopeMaskTextureHandle.class.getDeclaredField("INSTANCE");
        instance.setAccessible(true);
        Field view = ScopeMaskTextureHandle.class.getDeclaredField("view");
        view.setAccessible(true);
        view.set(instance.get(null), null);
        BorrowedScopeTextures.clear();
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
        TextureHandle handle = BorrowedScopeTextures.get(ScopeMaskTextureHandle.ID);
        return handle == null ? null : handle.textureView();
    }

    @Test
    void frameStartDoesNotAllocateBeforeTheScopeNeedsAMask() {
        assertFalse(ScopeMaskTarget.beginFrame());
        assertNull(ScopeMaskTarget.current());
        assertFalse(ScopeMaskTextureHandle.syncToMaskTarget());
        assertNull(preparedSnapshot());
        assertEquals(0, TextureTarget.allocations);
        assertEquals(0, RenderSystem.clears);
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
        assertNotNull(prepared);
        assertSame(first.getColorTextureView(), prepared);
        assertNotNull(BorrowedScopeTextures.get(ScopeMaskTextureHandle.ID).sampler());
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
        // A previous snapshot or the alias can still refer to this view.
        assertFalse(prior.closed);
        assertSame(prior, preparedSnapshot());
        assertFalse(ScopeMaskTarget.isAvailable());
        assertNull(ScopeMaskTarget.current());
        assertFalse(ScopeMaskTextureHandle.syncToMaskTarget());
        assertNull(ScopeMaskTarget.getOrCreate());
        assertFalse(ScopeMaskTarget.beginFrame());
    }

    @Test
    void clearFailureDiscardsTheReplacementButKeepsTheBorrowedViewAlive() {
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
    void failedOldTargetRetirementDoesNotDestroyTheNewBorrowedView() {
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
    void borrowedAliasDoesNotOwnTheTargetAndSyncIsIdempotent() {
        TextureTarget target = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        TextureHandle handle = BorrowedScopeTextures.get(ScopeMaskTextureHandle.ID);
        assertNotNull(handle);
        assertSame(target.getColorTextureView(), handle.textureView());
        assertFalse(target.getColorTextureView().closed);
        assertNotNull(handle.sampler());
    }

    @Test
    void recreationAfterExplicitCloseRetargetsTheExistingBorrowedHandle() {
        TextureTarget first = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        GpuTextureView oldView = preparedSnapshot();
        TextureHandle oldHandle = BorrowedScopeTextures.get(ScopeMaskTextureHandle.ID);
        ScopeMaskTarget.close();
        assertTrue(oldView.closed);
        assertNull(BorrowedScopeTextures.get(ScopeMaskTextureHandle.ID),
                "closed borrowed views are filtered out of aliases");
        TextureTarget next = ScopeMaskTarget.getOrCreate();
        assertNotSame(first, next);
        TextureHandle newHandle = BorrowedScopeTextures.get(ScopeMaskTextureHandle.ID);
        assertSame(oldHandle, newHandle, "the non-owning handle is refreshed in place");
        assertSame(next.getColorTextureView(), preparedSnapshot());
    }

    @Test
    void staleClosedAliasForAnotherIdIsDroppedOnPutOrGet() {
        TextureTarget target = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        Identifier other = Identifier.fromNamespaceAndPath("tacz", "borrowed_test");
        GpuTextureView closed = new GpuTextureView(target.getColorTexture());
        closed.close();
        TextureHandle stale = new TextureHandle() {
            @Override public GpuTextureView textureView() { return closed; }
            @Override public com.mojang.renderpearl.api.textures.GpuSampler sampler() {
                return BorrowedScopeTextures.get(ScopeMaskTextureHandle.ID).sampler();
            }
        };
        BorrowedScopeTextures.put(other, stale);
        assertNull(BorrowedScopeTextures.get(other));
        BorrowedScopeTextures.put(other, stale);
        assertNull(BorrowedScopeTextures.get(other),
                "put prunes already-closed aliases before inserting");
    }

    @Test
    void externalTargetDestructionInvalidatesBorrowedAliasWithoutClosingNewSelections() {
        TextureTarget target = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        GpuTextureView old = preparedSnapshot();
        target.destroyBuffers();
        assertTrue(old.closed);
        assertNull(preparedSnapshot());
        assertFalse(ScopeMaskTextureHandle.syncToMaskTarget(),
                "do not select clipped draws when the target no longer has a texture/view");
    }

    @Test
    void firstCreationInsideAnActivePassFailsClosedAndCleansCompletedTarget() {
        RenderSystem.activeRenderPass = true;
        assertNull(ScopeMaskTarget.getOrCreate());
        assertFalse(ScopeMaskTarget.isAvailable());
        assertNull(TextureTarget.lastCreated.getColorTexture());
        assertNull(TextureTarget.lastCreated.getColorTextureView());
        assertNull(preparedSnapshot());
        assertEquals(0, RenderSystem.clears);
        RenderSystem.activeRenderPass = false;
        assertNull(ScopeMaskTarget.getOrCreate(), "the failure latch prevents repeated render errors");
    }

    @Test
    void replacementCapturesAValidatedViewBeforePublishingIt() {
        TextureTarget first = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        GpuTextureView previous = preparedSnapshot();
        mc.getWindow().width++;
        // A second getter call during publication fails in this instrumented fixture.
        TextureTarget.throwOnNextViewRead = 2;
        assertDoesNotThrow(ScopeMaskTarget::beginFrame);
        assertNotSame(first, ScopeMaskTarget.current());
        assertTrue(previous.closed);
        assertFalse(preparedSnapshot().closed);
    }

    @Test
    void missingReplacementViewDisablesSelectionAndLeavesOldViewAlive() {
        TextureTarget first = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        GpuTextureView old = preparedSnapshot();
        mc.getWindow().width++;
        TextureTarget.omitNextView = true;
        assertFalse(ScopeMaskTarget.beginFrame());
        assertFalse(old.closed);
        assertSame(old, preparedSnapshot());
        assertFalse(ScopeMaskTarget.isAvailable());
        assertFalse(ScopeMaskTextureHandle.syncToMaskTarget());
        assertNull(ScopeMaskTarget.getOrCreate());
        assertNull(TextureTarget.lastCreated.getColorTextureView());
    }

    @Test
    void closeIsIdempotentAndResetsTheFrameSizeBaseline() {
        TextureTarget first = ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        GpuTextureView firstView = preparedSnapshot();
        ScopeMaskTarget.close();
        ScopeMaskTarget.close();
        assertTrue(firstView.closed);
        assertFalse(ScopeMaskTarget.beginFrame());
        assertFalse(ScopeMaskTextureHandle.syncToMaskTarget());
        TextureTarget second = ScopeMaskTarget.getOrCreate();
        assertNotSame(first, second);
        assertSame(second.getColorTextureView(), preparedSnapshot());
        assertTrue(ScopeMaskTarget.beginFrame());
    }

    @Test
    void samplerIsExposedThroughTheBorrowedTextureContract() {
        ScopeMaskTarget.getOrCreate();
        assertTrue(ScopeMaskTextureHandle.syncToMaskTarget());
        TextureHandle handle = BorrowedScopeTextures.get(ScopeMaskTextureHandle.ID);
        assertNotNull(handle);
        assertNotNull(handle.sampler());
        assertSame(handle, BorrowedScopeTextures.get(ScopeMaskTextureHandle.ID));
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