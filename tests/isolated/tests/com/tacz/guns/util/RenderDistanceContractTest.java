package com.tacz.guns.util;

import cn.sh1rocu.tacz.compat.meshloader.render.ScreenRenderTracker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.config.client.RenderConfig;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Scope and arithmetic only: no actual GUI extraction, mixin, or rendering. */
class RenderDistanceContractTest {
    @Test void screenExtractionAndExplicitPreviewScopesDoNotLeak() {
        assertFalse(RenderDistance.isGuiRender());
        ScreenRenderTracker.beginExtract();
        try {
            assertTrue(RenderDistance.isGuiRender());
            ScreenRenderTracker.beginExtract();
            ScreenRenderTracker.endExtract();
            assertTrue(RenderDistance.isGuiRender());
        } finally {
            ScreenRenderTracker.endExtract();
        }
        assertFalse(RenderDistance.isGuiRender());
        RenderDistance.beginScreenItemDraw();
        try { assertTrue(RenderDistance.isGuiRender()); }
        finally { RenderDistance.endScreenItemDraw(); }
        assertFalse(RenderDistance.isGuiRender());
    }
    @Test void lodComparisonDoesNotOverflowAtLargeConfiguredDistances() {
        var pose = new PoseStack();
        RenderConfig.GUN_LOD_RENDER_DISTANCE.value = Integer.MAX_VALUE;
        pose.last().pose().x = 100_000f;
        assertTrue(RenderDistance.inRenderHighPolyModelDistance(pose));
        RenderConfig.GUN_LOD_RENDER_DISTANCE.value = 128;
        pose.last().pose().x = 129;
        assertFalse(RenderDistance.inRenderHighPolyModelDistance(pose));
        pose.last().pose().x = 127;
        assertTrue(RenderDistance.inRenderHighPolyModelDistance(pose));
        RenderConfig.GUN_LOD_RENDER_DISTANCE.value = 0;
        assertFalse(RenderDistance.inRenderHighPolyModelDistance(pose));
        RenderDistance.beginScreenItemDraw();
        try { assertTrue(RenderDistance.inRenderHighPolyModelDistance(pose)); }
        finally { RenderDistance.endScreenItemDraw(); }
    }
}
