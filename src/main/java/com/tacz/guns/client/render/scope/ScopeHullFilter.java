package com.tacz.guns.client.render.scope;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

/** Projection-independent adaptive rejection of near-plane and radius outliers. */
final class ScopeHullFilter {
    private static final float RADIUS_OUTLIER_FACTOR = 5.0f;
    private static final float DEPTH_OUTLIER_FRACTION = 0.25f;

    private ScopeHullFilter() {}

    /** Each point contains slope X/Y and view depth; removes outliers in place. */
    static float[] trim(List<float[]> points) {
        int n = points.size();
        if (n < 3) return null;
        float[] xs = new float[n], ys = new float[n], depths = new float[n];
        for (int i = 0; i < n; i++) {
            xs[i] = points.get(i)[0];
            ys[i] = points.get(i)[1];
            depths[i] = points.get(i)[2];
        }
        float cx = median(xs.clone()), cy = median(ys.clone()), medianDepth = median(depths.clone());
        float[] radii = new float[n];
        for (int i = 0; i < n; i++) {
            float dx = xs[i] - cx, dy = ys[i] - cy;
            radii[i] = (float) Math.sqrt((double) dx * dx + (double) dy * dy);
        }
        float medianRadius = median(radii.clone());
        float depthFloor = DEPTH_OUTLIER_FRACTION * medianDepth;
        float radiusCeil = RADIUS_OUTLIER_FACTOR * medianRadius;
        boolean trimByRadius = medianRadius > 1.0e-6f;
        for (Iterator<float[]> it = points.iterator(); it.hasNext();) {
            float[] point = it.next();
            float dx = point[0] - cx, dy = point[1] - cy;
            if (point[2] < depthFloor || (trimByRadius && Math.sqrt((double) dx * dx + (double) dy * dy) > radiusCeil)) {
                it.remove();
            }
        }
        float maxRadius = 0;
        for (float[] point : points) {
            float dx = point[0] - cx, dy = point[1] - cy;
            maxRadius = Math.max(maxRadius, (float) Math.sqrt((double) dx * dx + (double) dy * dy));
        }
        return new float[]{cx, cy, medianRadius, maxRadius, medianDepth};
    }

    private static float median(float[] values) {
        if (values.length == 0) return 0;
        Arrays.sort(values);
        int mid = values.length / 2;
        return values.length % 2 == 1 ? values[mid] : (values[mid - 1] + values[mid]) * 0.5f;
    }
}
