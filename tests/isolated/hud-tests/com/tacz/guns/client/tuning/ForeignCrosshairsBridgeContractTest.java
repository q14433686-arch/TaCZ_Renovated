package com.tacz.guns.client.tuning;

import com.tacz.guns.client.tuning.foreign.ForeignCodes;
import com.tacz.guns.config.client.ViewTuningConfig;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.LinkedHashSet;

import static org.junit.jupiter.api.Assertions.*;

/** Production bridge and codecs with a synthetic window and config. */
class ForeignCrosshairsBridgeContractTest {
    private static final String CS = "cl_crosshairdot 0;cl_crosshairstyle 4;cl_crosshair_drawoutline 0;"
            + "cl_crosshaircolor_g 255;cl_crosshair_gap 7;cl_crosshair_thickness 4;"
            + "cl_crosshaircolor_b 0;cl_crosshaircolor_r 0;cl_crosshair_length 6";
    private static final String VAL = "0;P;c;5;h;0;0l;4;0o;2;0a;1;0f;0;1b;0";
    @BeforeAll static void init() { ViewTuningConfig.init(new ModConfigSpec.Builder()); }
    @BeforeEach void window() { Minecraft.getInstance().window.height = 1440; Minecraft.getInstance().window.scale = 4; }

    @Test void pasteUsesCurrentWindowAndSelectsDesigner() {
        var draft = new TuningValues.Draft();
        var result = ForeignCrosshairs.paste(CS, draft);
        assertNotNull(result);
        assertEquals("cs2_commands", result.source());
        assertEquals(ViewTuningConfig.Mode.DESIGNER, draft.get(ViewTuningConfig.MODE));
        assertEquals(0x00FF00, draft.get(ViewTuningConfig.RGB));
        assertEquals(1.5, draft.get(ViewTuningConfig.Dimension.LENGTH.option));
        assertEquals(1.25, draft.get(ViewTuningConfig.Dimension.GAP.option));
        assertEquals(1.0, draft.get(ViewTuningConfig.Dimension.THICKNESS.option));
    }

    @Test void invalidForeignInputLeavesTheEntireDraftUnchanged() {
        var draft = new TuningValues.Draft();
        assertNotNull(ForeignCrosshairs.paste(VAL, draft));
        String before = TuningShare.CROSSHAIR.encode(draft);
        for (String bad : new String[]{"0;P;c", "CS" + "9".repeat(44), "garbage", "x".repeat(16 * 1024 + 1)}) {
            assertNull(ForeignCrosshairs.paste(bad, draft));
            assertEquals(before, TuningShare.CROSSHAIR.encode(draft));
        }
    }

    @Test void valorantAndCs2ExportProduceReimportableApproximations() {
        var draft = new TuningValues.Draft();
        assertNotNull(ForeignCrosshairs.paste(VAL, draft));
        for (var game : ForeignCodes.Game.values()) {
            String code = ForeignCrosshairs.copy(draft, game, new LinkedHashSet<>());
            assertNotNull(code, game.toString());
            var back = new TuningValues.Draft();
            assertNotNull(ForeignCrosshairs.paste(code, back));
            assertEquals(ViewTuningConfig.Mode.DESIGNER, back.get(ViewTuningConfig.MODE));
            assertEquals(0x00FFFF, back.get(ViewTuningConfig.RGB));
        }
    }

    @Test void exportRefusesPresetAndUnrepresentableShape() {
        var draft = new TuningValues.Draft();
        assertNull(ForeignCrosshairs.copy(draft, ForeignCodes.Game.CS2, new LinkedHashSet<>()));
        draft.set(ViewTuningConfig.MODE, ViewTuningConfig.Mode.DESIGNER);
        draft.set(ViewTuningConfig.SHAPE, ViewTuningConfig.Shape.RING);
        assertNull(ForeignCrosshairs.copy(draft, ForeignCodes.Game.VALORANT, new LinkedHashSet<>()));
    }

    @Test void hud3RejectsLateInvalidValuesAndOldVersionsRejectNewFlagsAndShapes() {
        var draft = new TuningValues.Draft();
        assertNotNull(ForeignCrosshairs.paste(VAL, draft));
        String valid = TuningShare.CROSSHAIR.encode(draft);
        assertFalse(TuningShare.CROSSHAIR.decode(valid.substring(0, valid.lastIndexOf(',') + 1) + "999", draft));
        assertEquals(valid, TuningShare.CROSSHAIR.encode(draft));
        String old = "TACZ-HUD2:DESIGNER,CROSS_1,QUAD,ORIGINAL,3,ABCDEF,16.00,4.00,2.00,1.00,100,0.00,127,100,6.00,3.00,300";
        assertFalse(TuningShare.CROSSHAIR.decode(old, draft));
        assertFalse(TuningShare.CROSSHAIR.decode(old.replace("QUAD", "CROSS").replace("ORIGINAL,3,", "ORIGINAL,8,"), draft));
        assertEquals(valid, TuningShare.CROSSHAIR.encode(draft));
    }
}
