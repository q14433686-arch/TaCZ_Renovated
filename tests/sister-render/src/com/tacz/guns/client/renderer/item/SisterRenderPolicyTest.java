package com.tacz.guns.client.renderer.item;

import cn.sh1rocu.tacz.compat.meshloader.render.ScreenRenderTracker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.config.client.RenderConfig;
import com.tacz.guns.util.RenderDistance;

/** Production scope and projection math, with minimal rendering-context stubs. */
public final class SisterRenderPolicyTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static void near(double actual, double expected, double tolerance, String message) {
        if (Math.abs(actual - expected) > tolerance) throw new AssertionError(message + ": " + actual + " != " + expected);
    }
    public static void main(String[] args) {
        float ratio = FirstPersonRenderMath.muzzleLateralScale(55, 70);
        double itemTan = Math.tan(Math.toRadians(55) / 2);
        double worldTan = Math.tan(Math.toRadians(70) / 2);
        near(ratio, worldTan / itemTan, 1e-6, "world/item tangent ratio");
        near((0.237 * ratio) / worldTan, 0.237 / itemTan, 1e-6, "same projected X");
        near((-0.113 * ratio) / worldTan, -0.113 / itemTan, 1e-6, "same projected Y");
        near(FirstPersonRenderMath.muzzleLateralScale(70, 70), 1, 1e-6, "equal FOV");
        near(FirstPersonRenderMath.muzzleLateralScale(0, 70), 1, 1e-6, "invalid item FOV fallback");
        near(FirstPersonRenderMath.muzzleLateralScale(70, Double.NaN), 1, 1e-6, "invalid world FOV fallback");

        RenderConfig.GUN_LOD_RENDER_DISTANCE.distance = 5;
        PoseStack near = new PoseStack(3, 0, 0), far = new PoseStack(6, 0, 0);
        check(RenderDistance.inRenderHighPolyModelDistance(near), "near world item uses high model");
        check(!RenderDistance.inRenderHighPolyModelDistance(far), "far world item uses LOD");
        ScreenRenderTracker.setActive(true);
        check(RenderDistance.inRenderHighPolyModelDistance(far), "actual screen draw bypasses LOD");
        ScreenRenderTracker.setActive(false);
        check(!RenderDistance.inRenderHighPolyModelDistance(far), "opening a screen does not latch a timestamp");
        RenderDistance.beginScreenItemDraw();
        RenderDistance.beginScreenItemDraw();
        check(RenderDistance.isGuiRender(), "deferred screen PIP enters GUI scope");
        RenderDistance.endScreenItemDraw();
        check(RenderDistance.isGuiRender(), "nested scope remains active");
        RenderDistance.endScreenItemDraw();
        check(!RenderDistance.isGuiRender() && !RenderDistance.inRenderHighPolyModelDistance(far), "scope exits");
        RenderDistance.endScreenItemDraw();
        check(!RenderDistance.isGuiRender(), "extra close cannot make the depth negative");
        RenderConfig.GUN_LOD_RENDER_DISTANCE.distance = 0;
        check(RenderDistance.inRenderHighPolyModelDistance(far), "zero distance retains always-high semantics");
        System.out.println("First-person FOV and screen-owned LOD scope passed");
    }
}
