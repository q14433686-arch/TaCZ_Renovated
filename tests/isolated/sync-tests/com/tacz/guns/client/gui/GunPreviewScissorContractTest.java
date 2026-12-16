package com.tacz.guns.client.gui;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static com.tacz.guns.client.gui.GunPreviewFixture.*;

/** Actual extracted workbench preview method against synthetic GUI/scissor/item fixtures. */
class GunPreviewScissorContractTest {
    private final GunPreviewFixture rig = new GunPreviewFixture();
    private final GuiGraphicsExtractor gui = new GuiGraphicsExtractor();
    private final GunSmithTableRecipe recipe = new GunSmithTableRecipe();

    @BeforeEach void reset() { Minecraft.INSTANCE.resolver = new ItemModelResolver(); }

    @Test void noOuterScissorUsesOnlyTheWorkbenchPreview() {
        rig.render(gui, recipe);
        assertEquals(1, gui.submitted.size());
        var state = gui.submitted.get(0);
        assertEquals(new ScreenRectangle(103, 66, 128, 99), state.scissorArea());
        assertEquals(103, state.x0()); assertEquals(66, state.y0());
        assertEquals(231, state.x1()); assertEquals(165, state.y1());
        assertEquals(70f, state.scale()); assertEquals(15f, state.pitch()); assertEquals(90f, state.yaw());
        assertEquals(1f, state.offsetX()); assertEquals(-7.5f, state.offsetY());
        assertEquals(1, Minecraft.INSTANCE.resolver.updates);
    }

    @Test void inheritedScissorIntersectsTheWorkbenchPreview() {
        gui.outer = new ScreenRectangle(160, 80, 100, 30);
        rig.render(gui, recipe);
        assertEquals(1, gui.submitted.size());
        assertEquals(new ScreenRectangle(160, 80, 71, 30), gui.submitted.get(0).scissorArea());
    }

    @Test void completelyOutsideTouchingEdgeAndEmptyScissorsDoNotSubmit() {
        for (var outside : new ScreenRectangle[]{
                new ScreenRectangle(300, 300, 10, 10),
                new ScreenRectangle(231, 66, 10, 10),
                new ScreenRectangle(0, 0, 0, 0)}) {
            gui.outer = outside;
            rig.render(gui, recipe);
            assertTrue(gui.submitted.isEmpty(), "disjoint intersection must not be represented as a null/unclipped scissor");
        }
    }

    @Test void absentRecipeEmptyItemOrResolverDoNotSubmit() {
        rig.render(gui, null); assertTrue(gui.submitted.isEmpty());
        recipe.item.empty = true; rig.render(gui, recipe); assertTrue(gui.submitted.isEmpty());
        recipe.item.empty = false; Minecraft.INSTANCE.resolver = null;
        rig.render(gui, recipe); assertTrue(gui.submitted.isEmpty());
    }
}
