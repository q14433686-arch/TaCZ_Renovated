package com.tacz.guns.compat.iris;

import com.tacz.guns.compat.shader.ShaderCompat;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.pathways.HandRenderer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Actual NeoForge phase gate against a fake Iris API; not a GPU or published-Iris test. */
class IrisHandPhaseContractTest {
    private static final ItemStack STACK = new ItemStack(new Object());
    private final HandRenderer hand = HandRenderer.INSTANCE;

    @BeforeEach
    void reset() {
        ModList.irisLoaded = true;
        IrisApi.INSTANCE.shaderPack = true;
        hand.active = true;
        hand.solid = true;
        hand.translucent = false;
        hand.failTranslucency = false;
        IrisCompat.beginFrame();
    }

    @Test
    void gateUsesBothIrisPassAndItemTranslucency() {
        hand.solid = true; hand.translucent = false;
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
        hand.solid = false; hand.translucent = false;
        assertFalse(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
        hand.solid = true; hand.translucent = true;
        assertFalse(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
        hand.solid = false; hand.translucent = true;
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
    }

    @Test
    void gateLeavesUninstalledIrisOrDisabledShaderPackUnchanged() {
        hand.solid = false;
        ModList.irisLoaded = false;
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
        ModList.irisLoaded = true;
        IrisApi.INSTANCE.shaderPack = false;
        IrisCompat.beginFrame();
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
    }

    @Test
    void gateLeavesNonHandPassUnchanged() {
        hand.active = false;
        hand.solid = false;
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
    }

    @Test
    void reflectionFailureRetainsThePriorUnfilteredFallback() {
        hand.solid = false;
        hand.failTranslucency = true;
        assertTrue(ShaderCompat.shouldRenderInCurrentHandPhase(STACK));
    }
}
