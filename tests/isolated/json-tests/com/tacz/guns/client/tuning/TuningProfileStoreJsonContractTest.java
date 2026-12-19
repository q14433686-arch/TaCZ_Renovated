package com.tacz.guns.client.tuning;

import com.tacz.guns.config.client.ViewTuningConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Real store and supplied Gson implementation; config, platform and identifier are substitutes. */
class TuningProfileStoreJsonContractTest {
    private static final UUID OWNER = UUID.fromString("0b5e0528-8a78-4430-90f1-40eb1cd9fe1c");
    private static final String HUD1 = "TACZ-HUD1:DESIGNER,CROSS_1,CROSS,ORIGINAL,3,ABCDEF,16,4,2,1,100,0,127,100";
    private static final String HUD2 = "TACZ-HUD2:DESIGNER,CROSS_1,CROSS,ORIGINAL,3,ABCDEF,16.00,4.00,2.00,1.00,100,0.00,127,100,6.00,3.00,300";
    @TempDir Path directory;
    @BeforeAll static void init() { ViewTuningConfig.init(new ModConfigSpec.Builder()); }

    @Test void oldAccountAndOverridesMigrateThroughJsonDiskRoundTrip() throws Exception {
        var file = directory.resolve(OWNER + ".json");
        Files.writeString(file, """
                {"version":1,"position":"TACZ-POS1:0.500,-0.250,-1.000","default":"%s",
                 "types":{"rifle":"%s"},"guns":{"fixture:gun":"%s"}}
                """.formatted(HUD2, HUD1, HUD2), StandardCharsets.UTF_8);
        var store = new TuningProfileStore(directory, TuningValues.DEFAULTS);
        var profile = store.get(OWNER);
        for (var style : new TuningValues[]{profile.base(), profile.hud("rifle", null), profile.hud(null, "fixture:gun")}) {
            assertEquals(127, style.get(ViewTuningConfig.Measure.OPACITY.option));
            assertEquals(127, style.get(ViewTuningConfig.Measure.OUTLINE_OPACITY.option));
            assertEquals(0xABCDEF, style.get(ViewTuningConfig.RGB));
        }
        assertTrue(store.save(OWNER, profile));
        String json = Files.readString(file);
        assertEquals(3, json.split("TACZ-HUD3:", -1).length - 1);
        assertFalse(json.contains("TACZ-HUD1:"));
        assertFalse(json.contains("TACZ-HUD2:"));
        var reloaded = new TuningProfileStore(directory, TuningValues.DEFAULTS).get(OWNER);
        assertEquals(0.5, reloaded.base().get(ViewTuningConfig.Axis.X.option));
        assertEquals(127, reloaded.hud("rifle", null).get(ViewTuningConfig.Measure.OUTLINE_OPACITY.option));
    }

    @Test void corruptOrFutureProfilesAreNotOverwritten() throws Exception {
        String[] bad = {"not JSON", "{\"version\":2}", """
                {"version":1,"position":"TACZ-POS1:0.000,0.000,0.000","default":"TACZ-HUD4:future","types":{},"guns":{}}
                """};
        for (String source : bad) {
            var file = directory.resolve(OWNER + ".json");
            Files.writeString(file, source);
            var store = new TuningProfileStore(directory, TuningValues.DEFAULTS);
            var fallback = store.get(OWNER);
            assertFalse(store.save(OWNER, fallback));
            assertEquals(source, Files.readString(file));
        }
    }

    @Test void missingProfileSeedsExplicitNewOptionsAndPersistsThem() {
        var seed = new TuningValues.Draft();
        seed.set(ViewTuningConfig.OUTLINE, true);
        seed.set(ViewTuningConfig.Measure.OPACITY.option, 127);
        seed.set(ViewTuningConfig.Measure.OUTLINE_OPACITY.option, 42);
        seed.set(ViewTuningConfig.OUTER, true);
        var store = new TuningProfileStore(directory, seed);
        var profile = store.get(OWNER);
        assertEquals(42, profile.base().get(ViewTuningConfig.Measure.OUTLINE_OPACITY.option));
        assertTrue(profile.base().get(ViewTuningConfig.OUTER));
        assertTrue(store.save(OWNER, profile));
        var reloaded = new TuningProfileStore(directory, TuningValues.DEFAULTS).get(OWNER);
        assertEquals(42, reloaded.base().get(ViewTuningConfig.Measure.OUTLINE_OPACITY.option));
        assertEquals(127, reloaded.base().get(ViewTuningConfig.Measure.OPACITY.option));
    }

    @Test void accountAndOverridesArePreservedWithoutSharingWorkingCopies() {
        var store = new TuningProfileStore(directory, TuningValues.DEFAULTS);
        var working = store.get(OWNER).copy();
        var gun = new TuningValues.Draft(working.base());
        gun.set(ViewTuningConfig.RGB, 0x11EE55);
        working.setHud("rifle", "fixture:gun", gun);
        assertFalse(store.save(UUID.randomUUID(), working));
        assertTrue(store.save(OWNER, working));
        working.base().set(ViewTuningConfig.RGB, 0);
        var fresh = new TuningProfileStore(directory, TuningValues.DEFAULTS).get(OWNER);
        assertEquals(0x11EE55, fresh.hud("rifle", "fixture:gun").get(ViewTuningConfig.RGB));
        assertEquals(0xFFFFFF, fresh.base().get(ViewTuningConfig.RGB));
    }
}
