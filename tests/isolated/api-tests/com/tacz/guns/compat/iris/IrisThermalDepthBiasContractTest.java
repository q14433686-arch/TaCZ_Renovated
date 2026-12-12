package com.tacz.guns.compat.iris;

import com.mojang.blaze3d.systems.RenderSystem;
import net.irisshaders.iris.api.v0.IrisApi;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

import static org.junit.jupiter.api.Assertions.*;

/** Actual guard/state code against Java-only GL and device stand-ins; not a native/GPU test. */
class IrisThermalDepthBiasContractTest {
    @BeforeEach
    void reset() {
        ModList.irisLoaded = true;
        IrisApi.INSTANCE.shaderPack = true;
        IrisCompat.beginFrame();
        RenderSystem.backend = "OpenGL";
        RenderSystem.deviceUnavailable = false;
        RenderSystem.deviceQueries = 0;
        GL.present = true;
        GL.throwOnLookup = false;
        GL.alternate = false;
        GL11.calls = 0;
        GL11.enabled = false;
        GL11.factor = -0.25f;
        GL11.units = 3f;
    }

    @Test
    void vulkanNeverInvokesGlEvenIfThreadHasStaleCapabilities() {
        RenderSystem.backend = "Vulkan";
        assertNull(IrisThermalDepthBias.begin());
        IrisThermalDepthBias.apply();
        assertEquals(0, GL11.calls);
    }

    @Test
    void missingOrThrowingCapabilitiesNeverInvokeGl() {
        GL.present = false;
        assertNull(IrisThermalDepthBias.begin());
        GL.throwOnLookup = true;
        assertNull(IrisThermalDepthBias.begin());
        assertEquals(0, GL11.calls);
    }

    @Test
    void unknownAndUninitializedDevicesFailClosedButCanRecover() {
        RenderSystem.backend = "Other backend";
        assertNull(IrisThermalDepthBias.begin());
        RenderSystem.backend = null;
        assertNull(IrisThermalDepthBias.begin());
        RenderSystem.deviceUnavailable = true;
        assertNull(IrisThermalDepthBias.begin());
        assertEquals(0, GL11.calls);
        RenderSystem.deviceUnavailable = false;
        RenderSystem.backend = "OpenGL";
        try (var scope = IrisThermalDepthBias.begin()) {
            assertNotNull(scope);
            assertEquals(3, GL11.calls);
        }
    }

    @Test
    void openGlScopeRestoresPriorDisabledStateAndOffset() {
        try (var scope = IrisThermalDepthBias.begin()) {
            assertNotNull(scope);
            IrisThermalDepthBias.apply();
            assertTrue(GL11.enabled);
            assertEquals(2f, GL11.factor);
            assertEquals(2f, GL11.units);
        }
        assertFalse(GL11.enabled);
        assertEquals(-0.25f, GL11.factor);
        assertEquals(3f, GL11.units);
        int callsAfterClose = GL11.calls;
        IrisThermalDepthBias.apply();
        assertEquals(callsAfterClose, GL11.calls);
    }

    @Test
    void openGlScopeRestoresPriorEnabledState() {
        GL11.enabled = true;
        try (var scope = IrisThermalDepthBias.begin()) {
            assertNotNull(scope);
            IrisThermalDepthBias.apply();
        }
        assertTrue(GL11.enabled);
        assertEquals(-0.25f, GL11.factor);
        assertEquals(3f, GL11.units);
    }

    @Test
    void disabledPackDoesNotQueryBackendOrGl() {
        IrisApi.INSTANCE.shaderPack = false;
        IrisCompat.beginFrame();
        assertNull(IrisThermalDepthBias.begin());
        assertEquals(0, RenderSystem.deviceQueries);
        assertEquals(0, GL11.calls);
    }

    @Test
    void nestedScopesRestoreTheirOwnStateAndKeepTheOuterReplayActive() {
        try (var outer = IrisThermalDepthBias.begin()) {
            assertNotNull(outer);
            IrisThermalDepthBias.apply();
            try (var inner = IrisThermalDepthBias.begin()) {
                assertNotNull(inner);
                IrisThermalDepthBias.apply();
            }
            assertTrue(GL11.enabled);
            assertEquals(2f, GL11.factor);
            int before = GL11.calls;
            IrisThermalDepthBias.apply();
            assertEquals(before + 2, GL11.calls, "inner close must restore the outer replay");
        }
        assertFalse(GL11.enabled);
        assertEquals(-0.25f, GL11.factor);
        assertEquals(3f, GL11.units);
    }

    @Test
    void exceptionClosesReplayAndRestoresTheOriginalState() {
        assertThrows(IllegalArgumentException.class, () -> {
            try (var scope = IrisThermalDepthBias.begin()) {
                assertNotNull(scope);
                IrisThermalDepthBias.apply();
                throw new IllegalArgumentException("fixture body failure");
            }
        });
        assertFalse(GL11.enabled);
        assertEquals(-0.25f, GL11.factor);
        int before = GL11.calls;
        IrisThermalDepthBias.apply();
        assertEquals(before, GL11.calls);
    }

    @Test
    void missingContextDuringReplayNeverCallsGlAndClearsTheScope() {
        var scope = IrisThermalDepthBias.begin();
        assertNotNull(scope);
        IrisThermalDepthBias.apply();
        int before = GL11.calls;
        GL.present = false;
        IrisThermalDepthBias.apply();
        scope.close();
        assertEquals(before, GL11.calls);
        GL.present = true;
        IrisThermalDepthBias.apply();
        assertEquals(before, GL11.calls, "a failed restore must not leave replay active");
    }

    @Test
    void aDifferentCapabilitiesObjectIsNotUsedForApplyOrRestore() {
        var scope = IrisThermalDepthBias.begin();
        assertNotNull(scope);
        int before = GL11.calls;
        GL.alternate = true;
        IrisThermalDepthBias.apply();
        scope.close();
        assertEquals(before, GL11.calls);
        GL.alternate = false;
        IrisThermalDepthBias.apply();
        assertEquals(before, GL11.calls);
    }

    @Test
    void scopesRejectOutOfOrderCloseWithoutLosingTheActiveInnerScope() {
        var outer = IrisThermalDepthBias.begin();
        var inner = IrisThermalDepthBias.begin();
        assertNotNull(outer);
        assertNotNull(inner);
        try {
            assertThrows(IllegalStateException.class, outer::close);
            int before = GL11.calls;
            IrisThermalDepthBias.apply();
            assertEquals(before + 2, GL11.calls);
        } finally {
            inner.close();
            outer.close();
        }
        int before = GL11.calls;
        outer.close(); // idempotent
        assertEquals(before, GL11.calls);
    }

    @Test
    void otherThreadsCannotApplyOrCloseTheOwningThreadsScope() throws Exception {
        try (var scope = IrisThermalDepthBias.begin()) {
            assertNotNull(scope);
            int before = GL11.calls;
            Throwable[] failure = new Throwable[1];
            Thread other = new Thread(() -> {
                IrisThermalDepthBias.apply();
                try {
                    scope.close();
                } catch (Throwable ex) {
                    failure[0] = ex;
                }
            });
            other.start();
            other.join();
            assertInstanceOf(IllegalStateException.class, failure[0]);
            assertEquals(before, GL11.calls);
            IrisThermalDepthBias.apply();
            assertEquals(before + 2, GL11.calls);
        }
    }
}
