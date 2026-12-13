package com.tacz.guns.client.renderer.item;

/** Projection conversion for a first-person locator entering the world pass. */
public final class FirstPersonRenderMath {
    private FirstPersonRenderMath() {}

    /**
     * Preserve view-space depth and scale only X/Y so the locator has the same
     * screen position under the world projection as under the item projection.
     */
    public static float muzzleLateralScale(double itemFovDegrees, double worldFovDegrees) {
        double itemTan = Math.tan(Math.toRadians(itemFovDegrees) / 2);
        double worldTan = Math.tan(Math.toRadians(worldFovDegrees) / 2);
        if (!(itemTan > 1.0e-6)) return 1.0f;
        float ratio = (float) (worldTan / itemTan);
        return Float.isFinite(ratio) && ratio > 0 ? ratio : 1.0f;
    }
}
