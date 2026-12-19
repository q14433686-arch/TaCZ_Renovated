package com.tacz.guns.client.gui;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.tuning.TuningProfiles;
import com.tacz.guns.client.tuning.TuningShare;
import com.tacz.guns.config.client.ViewTuningConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Production Screen callbacks on a rebuildable fake widget tree; no game, real input, or font layout. */
class ViewTuningScreenContractTest {
    private static final String CS = "cl_crosshairdot 0;cl_crosshairstyle 4;cl_crosshair_drawoutline 0;"
            + "cl_crosshaircolor_g 255;cl_crosshair_gap 7;cl_crosshair_thickness 4;"
            + "cl_crosshaircolor_b 0;cl_crosshaircolor_r 0;cl_crosshair_length 6";
    private static final String PREFIX = "gui.tacz.view_tuning.";
    private final Minecraft mc = Minecraft.getInstance();
    private ViewTuningScreen screen;

    @BeforeEach void open() {
        ViewTuningConfig.init(new ModConfigSpec.Builder());
        TuningProfiles.reset();
        TimelessAPI.resetTestGuns();
        mc.player = new Minecraft.Player();
        mc.window.height = 1440;
        mc.window.scale = 4;
        ViewTuningScreen.open(null);
        screen = assertInstanceOf(ViewTuningScreen.class, mc.gui.screen());
        screen.init(400, 300);
        press("crosshair");
    }

    @AfterEach void close() {
        mc.gui.setScreen(null);
        mc.player = null;
    }

    @Test void foreignPasteExportAndBadInputUseTheActualCallbacks() {
        press("page.share");
        mc.keyboardHandler.setClipboard(CS);
        press("paste");
        assertEquals(ViewTuningConfig.Mode.DESIGNER, screen.draft().get(ViewTuningConfig.MODE));
        assertEquals(0x00FF00, screen.draft().get(ViewTuningConfig.RGB));
        assertEquals(1.5, screen.draft().get(ViewTuningConfig.Dimension.LENGTH.option));
        var preview = new GuiGraphicsExtractor();
        screen.extractRenderState(preview, 0, 0, 0);
        assertTrue(preview.texts.stream().anyMatch(s -> s.contains("foreign.imported")));
        assertTrue(preview.texts.stream().anyMatch(s -> s.contains("foreign.assumed.screen_height")));
        press("foreign.copy.cs2");
        assertTrue(mc.keyboardHandler.getClipboard().startsWith("CS"));
        String before = TuningShare.CROSSHAIR.encode(screen.draft());
        mc.keyboardHandler.setClipboard("not a valid code");
        press("paste");
        assertEquals(before, TuningShare.CROSSHAIR.encode(screen.draft()));
        preview = new GuiGraphicsExtractor();
        screen.extractRenderState(preview, 0, 0, 0);
        assertTrue(preview.texts.stream().anyMatch(s -> s.contains("bad_code")));
    }

    @Test void morePageValidatesOutlineColorAndCyclesOuterMotion() {
        press("mode.preset");
        assertEquals(ViewTuningConfig.Mode.DESIGNER, screen.draft().get(ViewTuningConfig.MODE));
        press("page.more");
        toggle("outline");
        var box = screen.widgets().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast)
                .filter(w -> w.getMessage().getString().equals(PREFIX + "outline_rgb")).findFirst().orElseThrow();
        box.setValue("#12345G");
        assertFalse(button("save").active);
        assertFalse(button("more.outer").active);
        box.setValue("#123456");
        assertTrue(button("save").active);
        assertEquals(0x123456, screen.draft().get(ViewTuningConfig.OUTLINE_RGB));
        press("more.outer");
        toggle("outer");
        press("outer_motion.both");
        assertTrue(screen.draft().get(ViewTuningConfig.INNER_FIXED));
        assertFalse(screen.draft().get(ViewTuningConfig.OUTER_FIXED));
        press("outer_motion.outer");
        assertFalse(screen.draft().get(ViewTuningConfig.INNER_FIXED));
        assertTrue(screen.draft().get(ViewTuningConfig.OUTER_FIXED));
        press("outer_motion.inner");
        assertTrue(screen.draft().get(ViewTuningConfig.INNER_FIXED));
        assertTrue(screen.draft().get(ViewTuningConfig.OUTER_FIXED));
        press("outer_motion.none");
        assertFalse(screen.draft().get(ViewTuningConfig.INNER_FIXED));
        assertFalse(screen.draft().get(ViewTuningConfig.OUTER_FIXED));
    }

    @Test void foreignImportRemainsDraftUntilSave() {
        press("page.share");
        mc.keyboardHandler.setClipboard(CS);
        press("paste");
        assertEquals(ViewTuningConfig.Mode.PRESET, TuningProfiles.current().base().get(ViewTuningConfig.MODE));
        press("save");
        assertNull(mc.gui.screen());
        assertEquals(ViewTuningConfig.Mode.DESIGNER, TuningProfiles.current().base().get(ViewTuningConfig.MODE));
        assertEquals(0x00FF00, TuningProfiles.current().base().get(ViewTuningConfig.RGB));
    }

    @Test void actualColorPickerPreservesHueWhenMovingFromWhiteToCyan() {
        press("page.color");
        var hue = colorSlider("hue");
        var saturation = colorSlider("saturation");
        hue.setTestValue(.5);
        assertEquals(0xFFFFFF, screen.draft().get(ViewTuningConfig.RGB));
        saturation.setTestValue(1);
        assertEquals(0x00FFFF, screen.draft().get(ViewTuningConfig.RGB));
        assertEquals("#00FFFF", colorBox().getValue());
    }

    @Test void actualColorPickerValidationAndSwatchesUpdateTheDraft() {
        press("page.color");
        colorBox().setValue("#nothex");
        assertFalse(button("save").active);
        assertFalse(button("page.more").active);
        var red = screen.widgets().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.getMessage().getString().equals("color.minecraft.red")).findFirst().orElseThrow();
        red.press();
        assertTrue(button("save").active);
        assertEquals("#FF0000", colorBox().getValue());
        assertEquals(0xFF0000, screen.draft().get(ViewTuningConfig.RGB));
    }

    @Test void browsingAGunDoesNotCreateAnOverride() {
        reopenWithHeldGun();
        press("page.rules");
        press("scope.gun");
        press("save");
        assertFalse(TuningProfiles.current().overrides("rifle", "fixture:rifle"));
    }

    @Test void foreignPasteCanBeSavedAsAGunOverrideWithoutChangingTheDefault() {
        reopenWithHeldGun();
        press("page.rules");
        press("scope.gun");
        press("page.share");
        mc.keyboardHandler.setClipboard(CS);
        press("paste");
        press("save");
        var saved = TuningProfiles.current();
        assertTrue(saved.overrides("rifle", "fixture:rifle"));
        assertEquals(ViewTuningConfig.Mode.PRESET, saved.base().get(ViewTuningConfig.MODE));
        assertEquals(ViewTuningConfig.Mode.DESIGNER, saved.hud("rifle", "fixture:rifle").get(ViewTuningConfig.MODE));
        assertEquals(0x00FF00, saved.hud("rifle", "fixture:rifle").get(ViewTuningConfig.RGB));
    }

    private void reopenWithHeldGun() {
        TimelessAPI.putTestGun("fixture:rifle", "rifle", "fixture.rifle.name");
        mc.player.held = new ItemStack(new TestGun());
        ViewTuningScreen.open(null);
        screen = assertInstanceOf(ViewTuningScreen.class, mc.gui.screen());
        screen.init(400, 300);
        press("crosshair");
    }

    private static final class TestGun extends Item implements IGun {
        @Override public Identifier getGunId(ItemStack stack) { return Identifier.parse("fixture:rifle"); }
    }

    private AbstractSliderButton colorSlider(String channel) {
        return screen.widgets().stream().filter(AbstractSliderButton.class::isInstance).map(AbstractSliderButton.class::cast)
                .filter(w -> w.getMessage().getString().startsWith(PREFIX + "value(" + PREFIX + channel))
                .findFirst().orElseThrow();
    }
    private EditBox colorBox() {
        return screen.widgets().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast)
                .filter(w -> w.getMessage().getString().equals(PREFIX + "rgb")).findFirst().orElseThrow();
    }

    private Button button(String key) {
        return screen.widgets().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(w -> w.getMessage().getString().equals(PREFIX + key)).findFirst()
                .orElseThrow(() -> new AssertionError("No button: " + key));
    }
    private void press(String key) {
        var button = button(key);
        assertTrue(button.active, key + " should be active");
        button.press();
    }
    private void toggle(String key) {
        var button = screen.widgets().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(w -> w.getMessage().getString().startsWith(PREFIX + "value(" + PREFIX + key))
                .findFirst().orElseThrow();
        assertTrue(button.active);
        button.press();
    }
}
