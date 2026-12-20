package com.tacz.guns.client.tuning;

import com.google.gson.JsonObject;
import com.tacz.guns.config.client.ViewTuningConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Production profile/share logic with a synthetic JSON tree (not Gson parsing or disk persistence). */
class TuningProfileMigrationContractTest {
    private static final String HUD1 = "TACZ-HUD1:DESIGNER,CROSS_1,CROSS,ORIGINAL,3,ABCDEF,16,4,2,1,100,0,127,100";
    private static final String HUD2 = "TACZ-HUD2:DESIGNER,CROSS_1,CROSS,ORIGINAL,3,ABCDEF,16.00,4.00,2.00,1.00,100,0.00,127,100,6.00,3.00,300";
    @BeforeAll static void init() { ViewTuningConfig.init(new ModConfigSpec.Builder()); }

    private static JsonObject legacy() {
        var input = new JsonObject();
        input.addProperty("version", 1);
        input.addProperty("position", "TACZ-POS1:0.500,-0.250,-1.000");
        input.addProperty("default", HUD2);
        var types = new JsonObject(); types.addProperty("rifle", HUD1); input.add("types", types);
        var guns = new JsonObject(); guns.addProperty("fixture:gun", HUD2); input.add("guns", guns);
        return input;
    }

    @Test void oldAccountAndOverridesMigrateWithoutLosingTheirMeaning() {
        var p = TuningProfile.parse(legacy());
        assertEquals(0.5, p.base().get(ViewTuningConfig.Axis.X.option));
        for (var style : new TuningValues[]{p.base(), p.hud("rifle", null), p.hud(null, "fixture:gun")}) {
            assertEquals(0xABCDEF, style.get(ViewTuningConfig.RGB));
            assertEquals(127, style.get(ViewTuningConfig.Measure.OPACITY.option));
            assertEquals(127, style.get(ViewTuningConfig.Measure.OUTLINE_OPACITY.option));
            assertEquals(1.0, style.get(ViewTuningConfig.Dimension.OUTLINE_WIDTH.option));
            assertFalse(style.get(ViewTuningConfig.OUTER));
        }
        var output = p.json();
        assertEquals("TACZ-POS1:0.500,-0.250,-1.000", output.get("position").getAsString());
        assertTrue(output.get("default").getAsString().startsWith("TACZ-HUD3:"));
        assertTrue(output.get("types").getAsJsonObject().get("rifle").getAsString().startsWith("TACZ-HUD3:"));
        assertTrue(output.get("guns").getAsJsonObject().get("fixture:gun").getAsString().startsWith("TACZ-HUD3:"));
    }

    @Test void invalidOverrideRejectsTheWholeProfile() {
        var input = legacy();
        input.get("guns").getAsJsonObject().addProperty("fixture:gun", "TACZ-HUD4:future");
        assertThrows(IllegalArgumentException.class, () -> TuningProfile.parse(input));
    }

    @Test void invalidProfileVersionAndInvalidGunKeyAreRejected() {
        var wrongVersion = legacy(); wrongVersion.addProperty("version", 2);
        assertThrows(IllegalArgumentException.class, () -> TuningProfile.parse(wrongVersion));
        var wrongKey = legacy(); var guns = new JsonObject(); guns.addProperty("Invalid Key", HUD2); wrongKey.add("guns", guns);
        assertThrows(IllegalArgumentException.class, () -> TuningProfile.parse(wrongKey));
    }
}
