package com.tacz.guns.mixin.client;

import cn.sh1rocu.tacz.compat.meshloader.config.MeshyConfig;
import cn.sh1rocu.tacz.compat.meshloader.render.GpuScopeFixture;
import cn.sh1rocu.tacz.compat.meshloader.render.ScreenRenderTracker;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tacz.guns.client.render.scope.ScopeMaskRenderer;
import com.tacz.guns.client.render.scope.ScopePipRenderer;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.util.RenderDistance;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.screens.Screen;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.Mixin;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Calls the full production mixin handlers manually and extracts the production GPU
 * decisions. Screen, renderer, MixinExtras, event order and GPU state are fixtures:
 * no bytecode transformation, game or actual rendering is executed here.
 */
class GuiScopeHookContractTest {
    private final ScreenExtractMixin screenMixin = new ScreenExtractMixin() {};
    private final GuiExtractMixin guiExtractMixin = new GuiExtractMixin() {};
    private final GuiRendererMixin guiMixin = new GuiRendererMixin() {};
    private final GuiGraphicsExtractor graphics = new GuiGraphicsExtractor();
    private final DeltaTracker deltaTracker = new DeltaTracker();

    @BeforeEach void reset() {
        assertFalse(RenderDistance.isGuiRender(), "a prior test leaked a scope");
        GpuScopeFixture.usable = true;
        GpuScopeFixture.gpuWorldDisabledThisSession = false;
        GpuScopeFixture.loggedScopeWorldSubmitInsideScopePass = false;
        MeshyConfig.GPU_WORLD.value = true;
        ScopeMaskRenderer.hand = false;
        ScopePipRenderer.scope = false;
        IrisCompat.shadow = false;
    }

    private static Method handler(Class<?> owner, String name, Class<?>... parameters) {
        try {
            Method method = owner.getDeclaredMethod(name, parameters);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void invoke(Method method, Object target, Object... args) {
        try {
            method.invoke(target, args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException runtime) throw runtime;
            if (e.getCause() instanceof Error error) throw error;
            throw new AssertionError(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private Method screenHandler() {
        return handler(ScreenExtractMixin.class, "tacz$screenExtract", GuiGraphicsExtractor.class,
                int.class, int.class, float.class, Operation.class);
    }

    private Method guiExtractHandler() {
        return handler(GuiExtractMixin.class, "tacz$extractGui", DeltaTracker.class,
                boolean.class, boolean.class, Operation.class);
    }

    private Method guiHandler() {
        return handler(GuiRendererMixin.class, "tacz$renderGui", Operation.class);
    }

    private void screen(Operation<Void> original) {
        invoke(screenHandler(), screenMixin, graphics, 17, 23, 0.5f, original);
    }

    private void guiExtract(Operation<Void> original) {
        invoke(guiExtractHandler(), guiExtractMixin, deltaTracker, true, false, original);
    }

    private void gui(Operation<Void> original) {
        invoke(guiHandler(), guiMixin, original);
    }

    private Operation<Void> dispatch(Screen screen) {
        return args -> {
            assertSame(graphics, args[0]);
            assertEquals(17, args[1]);
            assertEquals(23, args[2]);
            assertEquals(0.5f, args[3]);
            screen.extractRenderStateWithTooltipAndSubtitles((GuiGraphicsExtractor) args[0],
                    (int) args[1], (int) args[2], (float) args[3]);
            return null;
        };
    }

    @Test void annotationsNameTheEntrypointsRatherThanTheBaseVirtualMethod() {
        assertArrayEquals(new Class<?>[]{Screen.class}, ScreenExtractMixin.class.getAnnotation(Mixin.class).value());
        assertArrayEquals(new String[]{"extractRenderStateWithTooltipAndSubtitles"},
                screenHandler().getAnnotation(WrapMethod.class).method());
        assertArrayEquals(new Class<?>[]{Gui.class}, GuiExtractMixin.class.getAnnotation(Mixin.class).value());
        assertArrayEquals(new String[]{"extractRenderState"},
                guiExtractHandler().getAnnotation(WrapMethod.class).method());
        assertArrayEquals(new Class<?>[]{GuiRenderer.class}, GuiRendererMixin.class.getAnnotation(Mixin.class).value());
        assertArrayEquals(new String[]{"render"}, guiHandler().getAnnotation(WrapMethod.class).method());
    }

    @Test void subclassBeforeAndAfterSuperStayInsideTheSameScreenScope() {
        List<String> visited = new ArrayList<>();
        Screen fixture = new Screen() {
            @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float partial) {
                assertTrue(ScreenRenderTracker.isExtractingScreen());
                visited.add("before");
                super.extractRenderState(g, x, y, partial);
                assertTrue(RenderDistance.isGuiRender());
                visited.add("after");
            }
        };
        screen(dispatch(fixture));
        assertEquals(List.of("before", "after"), visited);
        assertFalse(RenderDistance.isGuiRender());
    }

    @Test void subclassThatNeverCallsSuperIsAlsoScoped() {
        Screen fixture = new Screen() {
            @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float partial) {
                assertTrue(ScreenRenderTracker.isExtractingScreen());
                assertFalse(GpuScopeFixture.shouldSubmitGpuWorld());
            }
        };
        screen(dispatch(fixture));
        assertFalse(ScreenRenderTracker.isExtractingScreen());
    }

    @Test void screenExceptionRestoresScopeAndPropagatesTheSameException() {
        var expected = new IllegalStateException("screen failed");
        var actual = assertThrows(IllegalStateException.class, () -> screen(args -> {
            assertTrue(RenderDistance.isGuiRender());
            throw expected;
        }));
        assertSame(expected, actual);
        assertFalse(RenderDistance.isGuiRender());
        assertTrue(GpuScopeFixture.shouldSubmitGpuWorld());
    }

    @Test void nestedScreenFailureRestoresTheOuterScope() {
        screen(outer -> {
            assertTrue(ScreenRenderTracker.isExtractingScreen());
            assertThrows(IllegalArgumentException.class, () -> screen(inner -> {
                assertTrue(ScreenRenderTracker.isExtractingScreen());
                throw new IllegalArgumentException("nested screen");
            }));
            assertTrue(ScreenRenderTracker.isExtractingScreen());
            return null;
        });
        assertFalse(ScreenRenderTracker.isExtractingScreen());
    }

    @Test void guiExtractScopesHudAndScreenEventsEvenWhenScreenPreIsCancelled() {
        List<String> visited = new ArrayList<>();
        guiExtract(args -> {
            assertArrayEquals(new Object[]{deltaTracker, true, false}, args);
            assertFalse(ScreenRenderTracker.isExtractingScreen(), "HUD precedes screen extraction");
            assertTrue(RenderDistance.isGuiRender());
            assertFalse(GpuScopeFixture.shouldSubmitGpuWorld());
            visited.add("hud");
            // Simulated NeoForge Pre cancels: neither a Screen wrapper nor a Post pair
            // is sufficient to delimit the full outer extraction in isolation.
            assertTrue(RenderDistance.isGuiRender());
            visited.add("screen-pre-cancel");
            assertFalse(GpuScopeFixture.shouldSubmitGpuWorld());
            visited.add("screen-post");
            return null;
        });
        assertEquals(List.of("hud", "screen-pre-cancel", "screen-post"), visited);
        assertFalse(RenderDistance.isGuiRender());
        assertTrue(GpuScopeFixture.shouldSubmitGpuWorld());
    }

    @Test void guiExtractKeepsOuterScopeAfterNestedScreenFailure() {
        guiExtract(args -> {
            assertTrue(RenderDistance.isGuiRender());
            assertFalse(ScreenRenderTracker.isExtractingScreen());
            assertThrows(IllegalStateException.class, () -> screen(inner -> {
                assertTrue(ScreenRenderTracker.isExtractingScreen());
                throw new IllegalStateException("screen callback failed");
            }));
            assertFalse(ScreenRenderTracker.isExtractingScreen());
            assertTrue(RenderDistance.isGuiRender(), "outer GUI extraction must remain scoped");
            assertFalse(GpuScopeFixture.shouldSubmitGpuWorld());
            return null;
        });
        assertFalse(RenderDistance.isGuiRender());
    }

    @Test void guiExtractFailureRestoresScopeAndPropagates() {
        var expected = new IllegalStateException("HUD failed");
        assertSame(expected, assertThrows(IllegalStateException.class, () -> guiExtract(args -> {
            assertTrue(RenderDistance.isGuiRender());
            throw expected;
        })));
        assertFalse(RenderDistance.isGuiRender());
        assertTrue(GpuScopeFixture.shouldSubmitGpuWorld());
    }

    @Test void guiExtractInsideDeferredDrawRestoresOuterScope() {
        gui(args -> {
            assertTrue(RenderDistance.isGuiRender());
            guiExtract(inner -> {
                assertTrue(RenderDistance.isGuiRender());
                return null;
            });
            assertTrue(RenderDistance.isGuiRender(), "outer GUI draw must remain scoped");
            assertFalse(GpuScopeFixture.shouldSubmitGpuWorld());
            return null;
        });
        assertFalse(RenderDistance.isGuiRender());
    }

    @Test void guiDrawScopeCoversDeferredEntityAndPrepareFrameUntilReturn() {
        List<String> visited = new ArrayList<>();
        gui(args -> {
            assertEquals(0, args.length);
            assertFalse(ScreenRenderTracker.isExtractingScreen(), "draw is later than screen extraction");
            assertTrue(RenderDistance.isGuiRender());
            visited.add("pip submit");
            assertFalse(GpuScopeFixture.shouldSubmitGpuWorld());
            visited.add("prepareFrame");
            assertTrue(RenderDistance.isGuiRender());
            return null;
        });
        assertEquals(List.of("pip submit", "prepareFrame"), visited);
        assertFalse(RenderDistance.isGuiRender());
        assertTrue(GpuScopeFixture.shouldSubmitGpuWorld());
    }

    @Test void guiFailureRestoresThePreviousNestedPreviewDepth() {
        RenderDistance.beginScreenItemDraw();
        try {
            var expected = new IllegalStateException("gui failed");
            assertSame(expected, assertThrows(IllegalStateException.class, () -> gui(args -> {
                assertTrue(RenderDistance.isGuiRender());
                throw expected;
            })));
            assertTrue(RenderDistance.isGuiRender(), "outer workbench preview must remain scoped");
        } finally {
            RenderDistance.endScreenItemDraw();
        }
        assertFalse(RenderDistance.isGuiRender());
    }

    @Test void worldAndHandGpuGatesRejectBothKindsOfGuiScope() {
        assertTrue(GpuScopeFixture.shouldSubmitGpuWorld());
        screen(args -> {
            assertFalse(GpuScopeFixture.shouldSubmitGpuWorld());
            return null;
        });
        assertTrue(GpuScopeFixture.shouldSubmitGpuWorld());
        gui(args -> {
            assertFalse(GpuScopeFixture.shouldSubmitGpuWorld());
            ScopeMaskRenderer.hand = true;
            assertFalse(GpuScopeFixture.shouldSubmitGpu());
            ScopeMaskRenderer.hand = false;
            return null;
        });
        ScopeMaskRenderer.hand = true;
        assertTrue(GpuScopeFixture.shouldSubmitGpu());
        assertFalse(GpuScopeFixture.shouldSubmitGpuWorld());
    }

    @Test void handGpuGateRejectsGuiEvenIfAHandPassFlagIsStale() {
        ScopeMaskRenderer.hand = true;
        assertTrue(GpuScopeFixture.shouldSubmitGpu());
        gui(args -> {
            assertFalse(GpuScopeFixture.shouldSubmitGpu());
            return null;
        });
        screen(args -> {
            assertFalse(GpuScopeFixture.shouldSubmitGpu());
            return null;
        });
        assertTrue(GpuScopeFixture.shouldSubmitGpu());
    }

    @Test void worldScopePipAndExistingDisableGatesKeepTheirMeaning() {
        ScopePipRenderer.scope = true;
        assertTrue(GpuScopeFixture.shouldSubmitGpuWorld(), "world scope PIP is not a GUI PIP");
        IrisCompat.shadow = true;
        assertFalse(GpuScopeFixture.shouldSubmitGpuWorld());
        IrisCompat.shadow = false;
        MeshyConfig.GPU_WORLD.value = false;
        assertFalse(GpuScopeFixture.shouldSubmitGpuWorld());
        MeshyConfig.GPU_WORLD.value = true;
        GpuScopeFixture.usable = false;
        assertFalse(GpuScopeFixture.shouldSubmitGpuWorld());
        ScopeMaskRenderer.hand = true;
        assertFalse(GpuScopeFixture.shouldSubmitGpu());
    }
}
