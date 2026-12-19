package com.tacz.guns.client.gui;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.tuning.TuningProfile;
import com.tacz.guns.client.tuning.TuningValues;
import com.tacz.guns.config.client.ViewTuningConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Production rule picker against a test-controlled index and stack, not a real gun-pack reload. */
class HudAssignmentsContractTest {
    @BeforeEach void prepare() {
        ViewTuningConfig.init(new ModConfigSpec.Builder());
        TimelessAPI.resetTestGuns();
        TimelessAPI.putTestGun("fixture:rifle", "rifle", "fixture.rifle.name");
        TimelessAPI.putTestGun("fixture:smg", "smg", "fixture.smg.name");
    }

    @Test void missingPackRulesRemainSearchableAndSelectable() {
        var profile = new TuningProfile();
        profile.setHud(null, "absent:gun", new TuningValues.Draft());
        profile.setHud("legacy", null, new TuningValues.Draft());
        var picker = new HudAssignments(profile, new ItemStack(new TestGun()));
        assertEquals(HudAssignments.Scope.DEFAULT, picker.scope);
        assertTrue(picker.available(HudAssignments.Scope.TYPE));
        assertTrue(picker.available(HudAssignments.Scope.GUN));
        picker.scope = HudAssignments.Scope.GUN;
        picker.select("absent:gun");
        assertEquals("absent:gun", picker.gun());
        assertNull(picker.type());
        assertEquals("absent:gun", picker.find("ABSENT"));
        assertEquals("fixture:rifle", picker.held());
        assertEquals("fixture:rifle", picker.step(1));
        picker.scope = HudAssignments.Scope.TYPE;
        picker.select("legacy");
        assertEquals("legacy", picker.type());
        assertEquals("legacy", picker.find("legacy"));
        assertEquals("rifle", picker.held());
    }

    @Test void heldGunOverrideTakesPrecedenceOverItsTypeOverride() {
        var profile = new TuningProfile();
        profile.setHud("rifle", null, new TuningValues.Draft());
        profile.setHud("rifle", "fixture:rifle", new TuningValues.Draft());
        var held = new ItemStack(new TestGun());
        var gunPicker = new HudAssignments(profile, held);
        assertEquals(HudAssignments.Scope.GUN, gunPicker.scope);
        assertEquals("rifle", gunPicker.type());
        assertEquals("fixture:rifle", gunPicker.gun());
        profile.inherit("rifle", "fixture:rifle");
        var typePicker = new HudAssignments(profile, held);
        assertEquals(HudAssignments.Scope.TYPE, typePicker.scope);
        assertEquals("rifle", typePicker.type());
        assertNull(typePicker.gun());
    }

    private static final class TestGun extends Item implements IGun {
        @Override public Identifier getGunId(ItemStack stack) { return Identifier.parse("fixture:rifle"); }
    }
}
