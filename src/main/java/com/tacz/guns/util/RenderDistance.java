package com.tacz.guns.util;

import cn.sh1rocu.tacz.compat.meshloader.render.ScreenRenderTracker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.config.client.RenderConfig;
import org.joml.Matrix4f;

public final class RenderDistance {
    // Render-thread scope for screen-owned draws that execute after Screen#render,
    // such as the workbench's picture-in-picture model preview. 1.2 replaces the
    // 500 ms timestamp window with this exact scope: a timestamp leaks into the
    // world extraction phase while a menu is open (every mesh gun on screen then
    // falls back to the collector), whereas the depth counter cannot.
    private static int screenItemDrawDepth;

    private RenderDistance() {
    }

    public static void beginScreenItemDraw() {
        screenItemDrawDepth++;
    }

    public static void endScreenItemDraw() {
        if (screenItemDrawDepth > 0) screenItemDrawDepth--;
    }

    /**
     * True only during screen drawing or a screen-owned deferred PIP draw.
     *
     * <p>Public to the mesh loader's near-range full-model exemption: the FIXED/HEAD
     * transform type shows up both in the world (statues, item frames, sheathed guns)
     * and in GUI previews (the gunsmith table). Only the non-GUI side may be exempted
     * by camera distance, otherwise high-poly models get drawn in full into item icons.</p>
     */
    public static boolean isGuiRender() {
        return screenItemDrawDepth > 0 || ScreenRenderTracker.isExtractingScreen();
    }

    public static boolean inRenderHighPolyModelDistance(PoseStack poseStack) {
        if (isGuiRender()) {
            return true;
        }
        int dist = RenderConfig.GUN_LOD_RENDER_DISTANCE.get();
        if (dist <= 0) {
            return true;
        }
        Matrix4f m = poseStack.last().pose();
        float x = m.m30();
        float y = m.m31();
        float z = m.m32();
        return (x * x + y * y + z * z) < (float) dist * dist;
    }
}
