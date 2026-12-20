package com.tacz.guns.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.guns.GunMod;
import com.tacz.guns.client.gui.ViewTuningScreen;
import com.tacz.guns.util.InputExtraCheck;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Vanilla queues the mapped mouse or keyboard click. Drain it even when the editor cannot open. */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class ViewTuningKey {
    public static final KeyMapping KEY = new KeyMapping("key.tacz.view_tuning.desc", InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(), TaCZKeyCategory.TACZ);

    /** Key mapping itself is registered in {@code ClientSetupEvent#onRegisterKeys}; tick hook is below. */
    public static void register() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        while (KEY.consumeClick()) {
            if (client.player != null && InputExtraCheck.isInGame()) ViewTuningScreen.open(null);
        }
    }

    private ViewTuningKey() {}
}
