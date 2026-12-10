package com.tacz.guns.client.input;

import net.neoforged.neoforge.client.event.InputEvent;
import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.config.client.KeyConfig;
import com.tacz.guns.config.sync.SyncConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.lwjgl.glfw.GLFW;

import static com.tacz.guns.util.InputExtraCheck.isInGame;

public class CrawlKey {
    public static final KeyMapping CRAWL_KEY = new KeyMapping("key.tacz.crawl.desc",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            TaCZKeyCategory.TACZ);

    private static boolean controllerDown;

    public static void setControllerDown(boolean down) {
        boolean released = controllerDown && !down;
        controllerDown = down;
        if (released) {
            releaseIfNotHeld();
        }
    }

    /**
     * 原版在失焦/切屏时可以清空按键状态而不发出物理释放事件 ——
     * 若此时正按着「按住下蹲」，状态会卡在爬行上。这里补一次兜底。
     */
    public static void cancelLostHold(Minecraft mc) {
        if (KeyConfig.HOLD_TO_CRAWL.get() && mc.player instanceof IClientPlayerGunOperator op && op.isCrawl()
                && (!isInGame() || (!CRAWL_KEY.isDown() && !controllerDown))) {
            op.crawl(false);
        }
    }

    static void releaseIfNotHeld() {
        if (!controllerDown && !CRAWL_KEY.isDown()) {
            onCrawlControllerPress(false);
        }
    }

    public static void onCrawlPress(InputEvent.Key event) {
        if (isInGame() && CRAWL_KEY.matches(new net.minecraft.client.input.KeyEvent(event.getKey(), event.getScanCode(), event.getModifiers()))) {
            if (!SyncConfig.ENABLE_CRAWL.get()) {
                return;
            }
            LocalPlayer player = Minecraft.getInstance().player;
            if (player == null || player.isSpectator() || player.isPassenger()) {
                return;
            }
            if (!(player instanceof IClientPlayerGunOperator operator)) {
                return;
            }
            if (player.getMainHandItem().getItem() instanceof IGun iGun) {
                // 如果不允许下蹲，则禁止进行下蹲
                if (!iGun.isCanCrawl(player.getMainHandItem())) {
                    IClientPlayerGunOperator.fromLocalPlayer(player).crawl(false);
                    return;
                }
                boolean action = true;
                if (!KeyConfig.HOLD_TO_CRAWL.get()) {
                    action = !operator.isCrawl();
                }
                if (event.getAction() == GLFW.GLFW_PRESS) {
                    IClientPlayerGunOperator.fromLocalPlayer(player).crawl(action);
                }
                if (KeyConfig.HOLD_TO_CRAWL.get() && event.getAction() == GLFW.GLFW_RELEASE) {
                    IClientPlayerGunOperator.fromLocalPlayer(player).crawl(false);
                }
            }
        }
    }

    public static boolean onCrawlControllerPress(boolean isPress) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!(player instanceof IClientPlayerGunOperator operator)) {
            return false;
        }
        boolean hold = KeyConfig.HOLD_TO_CRAWL.get();
        // 释放一个「按住」输入绝不能被「换了物品/改了配置/状态变了」拦住，
        // 否则玩家会永久保持爬行。
        if (!isPress) {
            if (hold) {
                operator.crawl(false);
            }
            return hold;
        }
        if (!isInGame()) {
            return false;
        }
        if (operator.isCrawl() && !hold) {
            operator.crawl(false);
            return true;
        }
        if (!SyncConfig.ENABLE_CRAWL.get() || player.isSpectator() || player.isPassenger()) {
            return false;
        }
        IGun gun = IGun.getIGunOrNull(player.getMainHandItem());
        if (gun == null ? !SyncConfig.ENABLE_CRAWL_WITHOUT_GUN.get() : !gun.isCanCrawl(player.getMainHandItem())) {
            return false;
        }
        operator.crawl(true);
        return true;
    }
}
