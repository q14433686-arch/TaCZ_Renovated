package com.tacz.guns.util;

import cn.sh1rocu.tacz.compat.meshloader.render.ScreenRenderTracker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.config.client.RenderConfig;
import org.joml.Matrix4f;

public final class RenderDistance {
    // Render-thread scope for screen-owned draws that execute after Screen#render,
    // such as the workbench's picture-in-picture model preview.
    private static int screenItemDrawDepth;

    public static boolean inRenderHighPolyModelDistance(PoseStack poseStack) {
        if (isGuiRender()) {
            return true;
        }
        int distance = RenderConfig.GUN_LOD_RENDER_DISTANCE.get();
        if (distance <= 0) {
            // 0 = 恒显高模（本线 1.21.11 回移植时钉死的语义，与枪包配置注释一致）。
            return true;
        }
        Matrix4f matrix4f = poseStack.last().pose();
        float viewDistance = matrix4f.m30() * matrix4f.m30() + matrix4f.m31() * matrix4f.m31() + matrix4f.m32() * matrix4f.m32();
        return viewDistance < distance * distance;
    }

    public static void beginScreenItemDraw() {
        screenItemDrawDepth++;
    }

    public static void endScreenItemDraw() {
        if (screenItemDrawDepth > 0) screenItemDrawDepth--;
    }

    /** True only during screen drawing or a screen-owned deferred PIP draw. */
    public static boolean isGuiRender() {
        return screenItemDrawDepth > 0 || ScreenRenderTracker.isRenderingScreen();
    }
}
