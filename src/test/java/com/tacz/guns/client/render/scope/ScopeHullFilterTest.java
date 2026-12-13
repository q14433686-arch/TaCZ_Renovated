package com.tacz.guns.client.render.scope;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScopeHullFilterTest {
    @Test void rejectsBothNearPlaneAndRadiusOutliers() {
        var points = new ArrayList<>(List.of(
                new float[]{-.2f, -.2f, 1}, new float[]{-.2f, .2f, 1},
                new float[]{.2f, -.2f, 1}, new float[]{.2f, .2f, 1},
                new float[]{2, 2, 1}, new float[]{.9f, 0, .01f}));
        assertNotNull(ScopeHullFilter.trim(points));
        assertEquals(4, points.size());
        for (float[] point : points) assertEquals(1f, point[2]);
    }

    @Test void coincidentGeometryDoesNotTriggerRadiusTrimming() {
        var points = new ArrayList<>(List.of(new float[]{1, 1, 2}, new float[]{1, 1, 2},
                new float[]{1, 1, 2}, new float[]{1.1f, 1, 2}));
        assertNotNull(ScopeHullFilter.trim(points));
        assertEquals(4, points.size());
    }
}
