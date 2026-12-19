package com.tacz.guns.client.tuning;

import com.tacz.guns.config.client.ViewTuningConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Actual share codec/config with synthetic config and client context; no screen or disk I/O. */
class TuningShareMigrationContractTest {
    private static final String HUD1 = "TACZ-HUD1:DESIGNER,CROSS_1,CROSS,ORIGINAL,3,ABCDEF,16,4,2,1,100,0,127,100";
    private static final String HUD2 = "TACZ-HUD2:DESIGNER,CROSS_1,CROSS,ORIGINAL,3,ABCDEF,16.00,4.00,2.00,1.00,100,0.00,127,100,6.00,3.00,300";

    @BeforeAll static void init() { ViewTuningConfig.init(new ModConfigSpec.Builder()); }

    @Test void newCodesUseHud3() {
        assertTrue(TuningShare.CROSSHAIR.encode(new TuningValues.Draft()).startsWith("TACZ-HUD3:"));
    }

    @Test void legacyHud1AndHud2AreStillAccepted() {
        for (String code : new String[]{HUD1, HUD2}) {
            var draft = new TuningValues.Draft();
            assertTrue(TuningShare.CROSSHAIR.decode(code, draft), code);
            assertEquals(ViewTuningConfig.Mode.DESIGNER, draft.get(ViewTuningConfig.MODE));
            assertEquals(0xABCDEF, draft.get(ViewTuningConfig.RGB));
            assertEquals(127, draft.get(ViewTuningConfig.Measure.OPACITY.option));
        }
    }

    @Test void badLegacyCodeDoesNotMutateTheDraft() {
        var draft = new TuningValues.Draft();
        assertTrue(TuningShare.CROSSHAIR.decode(HUD2, draft));
        String before = TuningShare.CROSSHAIR.encode(draft);
        assertFalse(TuningShare.CROSSHAIR.decode(HUD2.replace(",300", ",invalid"), draft));
        assertEquals(before, TuningShare.CROSSHAIR.encode(draft));
    }

    @Test void unknownHudVersionDoesNotMutateTheDraft() {
        var draft = new TuningValues.Draft();
        assertTrue(TuningShare.CROSSHAIR.decode(HUD2, draft));
        String before = TuningShare.CROSSHAIR.encode(draft);
        assertFalse(TuningShare.CROSSHAIR.decode(HUD2.replace("HUD2:", "HUD4:"), draft));
        assertEquals(before, TuningShare.CROSSHAIR.encode(draft));
    }

    @Test void positionCodeRemainsCompatible() {
        var draft = new TuningValues.Draft();
        assertTrue(TuningShare.POSITION.decode("TACZ-POS1:0.500,-0.250,-1.000", draft));
        assertEquals("TACZ-POS1:0.500,-0.250,-1.000", TuningShare.POSITION.encode(draft));
    }
}
