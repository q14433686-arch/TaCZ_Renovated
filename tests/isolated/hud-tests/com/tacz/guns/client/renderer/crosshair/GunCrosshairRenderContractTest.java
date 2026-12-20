package com.tacz.guns.client.renderer.crosshair;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.client.tuning.ForeignCrosshairs;
import com.tacz.guns.client.tuning.TuningShare;
import com.tacz.guns.client.tuning.TuningValues;
import com.tacz.guns.config.client.ViewTuningConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.joml.Matrix3x2f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/** Real crosshair/RingBand geometry and share bridge with a synthetic axis-aligned GUI, not a GPU. */
class GunCrosshairRenderContractTest {
    private static final String CS = "cl_crosshairdot 0;cl_crosshairstyle 4;cl_crosshair_drawoutline 0;cl_crosshaircolor_g 255;"
            + "cl_crosshair_gap 7;cl_crosshair_thickness 4;cl_crosshaircolor_b 0;cl_crosshaircolor_r 0;cl_crosshair_length 6";
    private static final String HUD2 = "TACZ-HUD2:DESIGNER,CROSS_1,CROSS,ORIGINAL,3,ABCDEF,16.00,4.00,2.00,1.00,100,0.00,127,100,6.00,3.00,300";
    @BeforeAll static void init() { ViewTuningConfig.init(new ModConfigSpec.Builder()); }

    @Test void designerGeometryMatchesReferencePixelCoordinatesAtSixScales() {
        Set<Long> screenshot = new TreeSet<>();
        for (int y=718; y<=721; y++) for (int x=1267; x<=1292; x++) if (x<=1272 || x>=1287) screenshot.add((long)y<<16 | x);
        for (int x=1278; x<=1281; x++) for (int y=707; y<=732; y++) if (y<=712 || y>=727) screenshot.add((long)y<<16 | x);
        assertEquals(96, screenshot.size());
        for (int scale=1; scale<=6; scale++) {
            Minecraft.getInstance().window.height = 1440; Minecraft.getInstance().window.scale = scale;
            var draft = new TuningValues.Draft(); assertNotNull(ForeignCrosshairs.paste(CS, draft));
            var gui = new GuiGraphicsExtractor(); gui.pose().scale(scale,scale);
            GunCrosshair.draw(gui,1280f/scale,720f/scale,draft);
            Set<Long> pixels = new TreeSet<>();
            for (var r : gui.fills) {
                assertEquals(0xFF00FF00, r.color());
                for (int y=(int)Math.floor(r.top()); y<=r.bottom(); y++) for (int x=(int)Math.floor(r.left()); x<=r.right(); x++)
                    if (x+.5f>r.left() && x+.5f<r.right() && y+.5f>r.top() && y+.5f<r.bottom()) pixels.add((long)y<<16 | x);
            }
            assertEquals(screenshot,pixels,"GUI scale " + scale);
        }
    }

    @Test void legacyOutlineKeepsItsOriginalOpacityAndBlackColor() {
        var draft = new TuningValues.Draft(); assertTrue(TuningShare.CROSSHAIR.decode(HUD2,draft));
        var gui = new GuiGraphicsExtractor(); GunCrosshair.draw(gui,0,0,draft);
        assertTrue(gui.fills.stream().anyMatch(r -> r.color() == 0x7F000000));
        assertTrue(gui.fills.stream().anyMatch(r -> r.color() == 0x7FABCDEF));
        assertTrue(gui.fills.stream().allMatch(r -> r.color() == 0x7F000000 || r.color() == 0x7FABCDEF));
    }

    @Test void quadProducesFourArcsAndOuterLinesUseTheirOwnOpacity() {
        var quad = new TuningValues.Draft();
        quad.set(ViewTuningConfig.MODE,ViewTuningConfig.Mode.DESIGNER);
        quad.set(ViewTuningConfig.SHAPE,ViewTuningConfig.Shape.QUAD);
        quad.set(ViewTuningConfig.DOT,false);
        var gui = new GuiGraphicsExtractor(); GunCrosshair.draw(gui,0,0,quad);
        assertEquals(4,gui.submitted.size());
        for (var state : gui.submitted) {
            var band = assertInstanceOf(RingBand.class,state);
            assertTrue(band.sweep() > 0 && band.sweep() < Math.PI/2);
            var vertices = new CountingVertices(); band.buildVertices(vertices);
            assertTrue(vertices.count >= 4 && vertices.count % 4 == 0);
        }
        var lines = new TuningValues.Draft();
        lines.set(ViewTuningConfig.MODE,ViewTuningConfig.Mode.DESIGNER);
        lines.set(ViewTuningConfig.OUTER,true); lines.set(ViewTuningConfig.DOT,false);
        var g = new GuiGraphicsExtractor(); GunCrosshair.draw(g,0,0,lines);
        assertEquals(8,g.fills.size());
        assertEquals(4,g.fills.stream().filter(r -> r.color() >>> 24 == 90).count());
        assertEquals(4,g.fills.stream().filter(r -> r.color() >>> 24 == 230).count());
    }

    @Test void transparentInnerLinesDoNotHideVisibleOuterLines() {
        var draft = new TuningValues.Draft();
        draft.set(ViewTuningConfig.MODE, ViewTuningConfig.Mode.DESIGNER);
        draft.set(ViewTuningConfig.Measure.OPACITY.option, 0);
        draft.set(ViewTuningConfig.DOT, false);
        draft.set(ViewTuningConfig.OUTER, true);
        draft.set(ViewTuningConfig.Measure.OUTER_OPACITY.option, 91);
        var gui = new GuiGraphicsExtractor();
        GunCrosshair.draw(gui, 0, 0, draft);
        assertEquals(4, gui.fills.stream().filter(r -> r.color() >>> 24 == 91).count());
        assertTrue(gui.fills.stream().noneMatch(r -> r.color() >>> 24 != 0 && r.color() >>> 24 != 91));
    }

    @Test void transparentDesignerFillDoesNotHideAnIndependentOutline() {
        for (var shape : new ViewTuningConfig.Shape[]{ViewTuningConfig.Shape.CROSS, ViewTuningConfig.Shape.RING, ViewTuningConfig.Shape.QUAD}) {
            var draft = new TuningValues.Draft();
            draft.set(ViewTuningConfig.MODE, ViewTuningConfig.Mode.DESIGNER);
            draft.set(ViewTuningConfig.SHAPE, shape);
            draft.set(ViewTuningConfig.Measure.OPACITY.option, 0);
            draft.set(ViewTuningConfig.DOT, false);
            draft.set(ViewTuningConfig.OUTLINE, true);
            draft.set(ViewTuningConfig.OUTLINE_RGB, 0x123456);
            draft.set(ViewTuningConfig.Measure.OUTLINE_OPACITY.option, 111);
            var gui = new GuiGraphicsExtractor();
            GunCrosshair.draw(gui, 0, 0, draft);
            long outlines = gui.fills.stream().filter(r -> r.color() == 0x6F123456).count()
                    + gui.submitted.stream().filter(s -> ((RingBand) s).color() == 0x6F123456).count();
            assertTrue(outlines > 0, "no independently visible outline for " + shape);
        }
    }

    @Test void transparentOuterFillCanStillHaveAnIndependentOutline() {
        var draft = new TuningValues.Draft();
        draft.set(ViewTuningConfig.MODE, ViewTuningConfig.Mode.DESIGNER);
        draft.set(ViewTuningConfig.Dimension.LENGTH.option, 0d);
        draft.set(ViewTuningConfig.DOT, false);
        draft.set(ViewTuningConfig.OUTER, true);
        draft.set(ViewTuningConfig.Measure.OUTER_OPACITY.option, 0);
        draft.set(ViewTuningConfig.OUTLINE, true);
        draft.set(ViewTuningConfig.Measure.OUTLINE_OPACITY.option, 111);
        var gui = new GuiGraphicsExtractor();
        GunCrosshair.draw(gui, 0, 0, draft);
        assertTrue(gui.fills.stream().anyMatch(r -> r.color() >>> 24 == 111));
    }

    @Test void outerAndInnerMotionFlagsMoveTheirOwnGeometry() {
        for (boolean innerFixed : new boolean[]{false, true}) for (boolean outerFixed : new boolean[]{false, true}) {
            var draft = new TuningValues.Draft();
            draft.set(ViewTuningConfig.MODE, ViewTuningConfig.Mode.DESIGNER);
            draft.set(ViewTuningConfig.DOT, false);
            draft.set(ViewTuningConfig.DYNAMIC, true);
            draft.set(ViewTuningConfig.OUTER, true);
            draft.set(ViewTuningConfig.INNER_FIXED, innerFixed);
            draft.set(ViewTuningConfig.OUTER_FIXED, outerFixed);
            var still = new GuiGraphicsExtractor(); var fired = new GuiGraphicsExtractor();
            GunCrosshair.draw(still, 0, 0, draft, 1000, 0);
            GunCrosshair.draw(fired, 0, 0, draft, 1000, 1);
            float innerDelta = farthestRight(fired, 230) - farthestRight(still, 230);
            float outerDelta = farthestRight(fired, 90) - farthestRight(still, 90);
            assertEquals(innerFixed ? 0 : 3, innerDelta, 1e-5);
            assertEquals(outerFixed ? 0 : 3, outerDelta, 1e-5);
        }
    }

    @Test void transparentImageModesStillSkipAllDrawing() {
        for (var mode : new ViewTuningConfig.Mode[]{ViewTuningConfig.Mode.PRESET, ViewTuningConfig.Mode.PNG}) {
            var draft = new TuningValues.Draft();
            draft.set(ViewTuningConfig.MODE, mode);
            draft.set(ViewTuningConfig.OUTLINE, true);
            draft.set(ViewTuningConfig.OUTER, true);
            draft.set(ViewTuningConfig.Measure.OPACITY.option, 0);
            var hidden = new GuiGraphicsExtractor();
            GunCrosshair.draw(hidden, 0, 0, draft);
            assertEquals(0, hidden.blits);
            assertTrue(hidden.fills.isEmpty() && hidden.submitted.isEmpty());
            draft.set(ViewTuningConfig.Measure.OPACITY.option, 255);
            var visible = new GuiGraphicsExtractor();
            GunCrosshair.draw(visible, 0, 0, draft);
            assertTrue(visible.blits > 0, "visible " + mode + " must submit a texture");
        }
    }

    private static float farthestRight(GuiGraphicsExtractor gui, int alpha) {
        return (float) gui.fills.stream().filter(r -> r.color() >>> 24 == alpha)
                .mapToDouble(GuiGraphicsExtractor.Rect::right).max().orElseThrow();
    }

    @Test void ringSubmissionHonorsEmptyScissorsAndRejectsInvisibleGeometry() {
        var gui = new GuiGraphicsExtractor();
        RingBand.arc(gui,1,1,5,5,0,0,0xFFFFFFFF);
        RingBand.arc(gui,1,1,5,5,0,1,0x00FFFFFF);
        assertTrue(gui.submitted.isEmpty());
        gui.scissor = new ScreenRectangle(20,20,5,5);
        RingBand.draw(gui,1,1,5,5,0xFFFFFFFF);
        assertTrue(gui.submitted.isEmpty());
        gui.scissor = null;
        RingBand.arc(gui,1,1,5,5,0,20,0xFFFFFFFF);
        var ring = assertInstanceOf(RingBand.class,gui.submitted.getFirst());
        assertEquals(2*Math.PI,ring.sweep(),1e-5);
        var vertices = new CountingVertices(); ring.buildVertices(vertices);
        assertEquals(128,vertices.count);
    }

    private static final class CountingVertices implements VertexConsumer {
        int count;
        public VertexConsumer addVertexWith2DPose(Matrix3x2f pose,float x,float y) { count++; return this; }
        public VertexConsumer setColor(int color) { return this; }
    }
}
