package com.tacz.guns.client.model;

import com.tacz.guns.util.InputExtraCheck;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Production input gate over a fake window/GUI/mouse; no real keyboard or event bus. */
class InputContextContractTest {
    private final Minecraft mc = Minecraft.getInstance();
    @BeforeEach void reset() {
        mc.player = new LocalPlayer(); mc.gui.screen = mc.gui.overlay = null;
        mc.mouseHandler = new Minecraft.MouseHandler(); mc.active = true;
    }

    @Test void inputRequiresAPlayerNoOverlayOrScreenGrabbedMouseAndFocusedWindow() {
        assertTrue(InputExtraCheck.isInGame());
        mc.player = null; assertFalse(InputExtraCheck.isInGame()); mc.player = new LocalPlayer();
        mc.gui.screen = new Object(); assertFalse(InputExtraCheck.isInGame()); mc.gui.screen = null;
        mc.gui.overlay = new Object(); assertFalse(InputExtraCheck.isInGame()); mc.gui.overlay = null;
        mc.mouseHandler.grabbed = false; assertFalse(InputExtraCheck.isInGame()); mc.mouseHandler.grabbed = true;
        mc.active = false; assertFalse(InputExtraCheck.isInGame()); mc.active = true;
        mc.mouseHandler = null; assertFalse(InputExtraCheck.isInGame());
    }

    @Test void allCombinationsFailClosedExceptTheFullyActiveContext() {
        for (int mask = 0; mask < 32; mask++) {
            mc.player = (mask & 1) != 0 ? new LocalPlayer() : null;
            mc.gui.screen = (mask & 2) != 0 ? null : new Object();
            mc.gui.overlay = (mask & 4) != 0 ? null : new Object();
            mc.mouseHandler.grabbed = (mask & 8) != 0;
            mc.active = (mask & 16) != 0;
            assertEquals(mask == 31, InputExtraCheck.isInGame(), "mask=" + mask);
        }
    }
}
