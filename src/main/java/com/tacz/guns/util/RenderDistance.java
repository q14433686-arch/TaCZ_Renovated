package com.tacz.guns.util;

import com.mojang.blaze3d.vertex.PoseStack;
import cn.sh1rocu.tacz.compat.meshloader.render.ScreenRenderTracker;
import com.tacz.guns.config.client.RenderConfig;
import org.joml.Matrix4f;

public final class RenderDistance {
    private static int guiPhaseDepth;

    private RenderDistance() {
    }

    /**
     * 是否处在「该画高精度模型」的距离内。
     *
     * <p>1.2.0 口径：GUI 提取或显式的延迟绘制作用域内一律高精度；
     * {@code GunLodRenderDistance <= 0} 按配置注释「0 means always display」= 恒用 LOD。</p>
     */
    public static boolean inRenderHighPolyModelDistance(PoseStack poseStack) {
        if (isGuiRender()) {
            return true;
        }
        int distance = RenderConfig.GUN_LOD_RENDER_DISTANCE.get();
        if (distance <= 0) {
            return false;
        }
        Matrix4f matrix4f = poseStack.last().pose();
        float viewDistance = matrix4f.m30() * matrix4f.m30() + matrix4f.m31() * matrix4f.m31() + matrix4f.m32() * matrix4f.m32();
        return viewDistance < (float) distance * distance;
    }

    /** Render-thread-only scope for GUI extraction, deferred drawing and explicit previews. */
    public static void beginGuiPhase() {
        ++guiPhaseDepth;
    }

    public static void endGuiPhase() {
        if (guiPhaseDepth > 0) {
            --guiPhaseDepth;
        }
    }

    /** Retain the original entry points for callers that explicitly scope a preview. */
    public static void beginScreenItemDraw() {
        beginGuiPhase();
    }

    public static void endScreenItemDraw() {
        endGuiPhase();
    }

    /** True inside GUI extraction/drawing or a separately invoked Screen entry point. */
    public static boolean isGuiRender() {
        return guiPhaseDepth > 0 || ScreenRenderTracker.isExtractingScreen();
    }
}
