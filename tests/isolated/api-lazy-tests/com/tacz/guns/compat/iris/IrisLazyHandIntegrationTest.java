package com.tacz.guns.compat.iris;

import com.tacz.guns.compat.shader.ShaderCompat;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.pathways.HandRenderer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Production facades in a fresh JVM with a lazy Iris-shaped class, not a published Iris jar. */
class IrisLazyHandIntegrationTest {
    private static final ItemStack STACK = new ItemStack(new Object());

    @BeforeEach
    void reset() {
        HandRenderer.closeInstance();
        ModList.irisLoaded = true;
        IrisApi.INSTANCE.shaderPack = true;
        IrisCompat.beginFrame();
    }

    @Test
    void observingNullInstanceNeverCreatesIt() {
        int constructions = HandRenderer.constructions;
        assertFalse(IrisCompat.isHandRendererActive());
        assertTrue(IrisCompat.isHandRenderingSolid());
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
        assertNull(HandRenderer.peekInstance());
        assertEquals(constructions, HandRenderer.constructions);
    }

    @Test
    void sameFrameSeesLivePhaseAndBothItemTranslucencies() {
        HandRenderer hand = HandRenderer.getInstance();
        hand.active = true;
        assertTrue(IrisCompat.isHandRendererActive());
        hand.solid = true; hand.translucent = false;
        assertTrue(IrisCompat.isHandRenderingSolid());
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
        hand.solid = false;
        assertFalse(IrisCompat.isHandRenderingSolid());
        assertFalse(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
        hand.translucent = true;
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
        hand.solid = true;
        assertFalse(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
    }

    @Test
    void closingAndRecreatingNeverUsesTheOldInstance() {
        HandRenderer old = HandRenderer.getInstance();
        old.active = true; old.solid = true;
        assertTrue(IrisCompat.isHandRendererActive());
        HandRenderer.closeInstance();
        assertFalse(IrisCompat.isHandRendererActive());
        assertTrue(IrisCompat.isHandRenderingSolid());
        HandRenderer next = HandRenderer.getInstance();
        assertNotSame(old, next);
        next.active = true; next.solid = false; next.translucent = false;
        assertTrue(IrisCompat.isHandRendererActive());
        assertFalse(IrisCompat.isHandRenderingSolid());
        assertFalse(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
    }

    @Test
    void inactiveAndDisabledPathsKeepPriorUnfilteredBehavior() {
        HandRenderer hand = HandRenderer.getInstance();
        hand.active = false; hand.solid = false;
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
        hand.active = true;
        ModList.irisLoaded = false;
        assertFalse(IrisCompat.isHandRendererActive());
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
        ModList.irisLoaded = true;
        IrisApi.INSTANCE.shaderPack = false;
        IrisCompat.beginFrame();
        assertFalse(IrisCompat.isHandRendererActive());
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
    }

    @Test
    void translucencyExceptionStillUsesUnfilteredFallback() {
        HandRenderer hand = HandRenderer.getInstance();
        hand.active = true; hand.solid = false; hand.failTranslucency = true;
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
    }
}
