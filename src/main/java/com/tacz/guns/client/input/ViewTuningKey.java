package com.tacz.guns.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.guns.client.gui.ViewTuningScreen;
import com.tacz.guns.util.InputExtraCheck;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Vanilla queues the mapped mouse or keyboard click. Drain it even when the editor cannot open. */
public final class ViewTuningKey {
    public static final KeyMapping KEY = new KeyMapping("key.tacz.view_tuning.desc", InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(), TaCZKeyCategory.TACZ);

    /** NeoForge：键位在 ClientSetupEvent#onRegisterKeys 注册，轮询由 ClientGameEvents#onClientTickPost 驱动。 */
    public static void tick(Minecraft client) {
        while (KEY.consumeClick()) {
            if (client.player != null && InputExtraCheck.isInGame()) ViewTuningScreen.open(null);
        }
    }

    private ViewTuningKey() {}
}