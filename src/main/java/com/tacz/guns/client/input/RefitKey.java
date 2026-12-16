package com.tacz.guns.client.input;

import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.gui.GunRefitScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.lwjgl.glfw.GLFW;
import com.mojang.blaze3d.platform.InputConstants;

import static com.tacz.guns.util.InputExtraCheck.isInGame;

public class RefitKey {
    public static final KeyMapping REFIT_KEY = new KeyMapping("key.tacz.refit.desc",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            TaCZKeyCategory.TACZ);

    /** 1.2.0：GunInputHandler 按键位分发入口（边沿已由分发器判定）。 */
    static void onRefitPress() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) {
            return;
        }
        if (isInGame()) {
            if (IGun.mainHandHoldGun(player) && Minecraft.getInstance().gui.screen() == null) {
                // 1.2：正在蓄力（charge）时不允许开镜/改装界面打断。
                if (IClientPlayerGunOperator.fromLocalPlayer(player).isCharging()) {
                    return;
                }
                IGun iGun = IGun.getIGunOrNull(player.getMainHandItem());
                if (iGun != null && iGun.hasAttachmentLock(player.getMainHandItem())) {
                    return;
                }
                Minecraft.getInstance().gui.setScreen(new GunRefitScreen());
            }
        }
    }
}
