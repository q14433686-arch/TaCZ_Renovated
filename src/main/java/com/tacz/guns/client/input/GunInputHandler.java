package com.tacz.guns.client.input;

import net.neoforged.neoforge.client.event.InputEvent;
import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.gui.GunRefitScreen;
import com.tacz.guns.client.gui.ViewTuningScreen;
import com.tacz.guns.client.gui.overlay.DisplayCaseLockHint;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import java.util.List;
import static com.tacz.guns.util.InputExtraCheck.isInGame;

/**
 * Both device events carry the native 26.2 physical key; dispatch each edge exactly once.
 * 1.2.0：键盘/鼠标边沿统一由本类分发（姊妹线同一架构；本类用 NeoForge InputEvent 接线，
 * 26.2 的 KEYSYM/GLFW 常量与 isKeyDown(window, key) 签名）。
 */
public final class GunInputHandler {
    public static final KeyMapping UNLOAD_KEY = new KeyMapping("key.tacz.unload.desc", InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(), TaCZKeyCategory.TACZ);
    public static final KeyMapping VIEW_TUNING_KEY = new KeyMapping("key.tacz.view_tuning.desc", InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(), TaCZKeyCategory.TACZ);
    private record Binding(KeyMapping mapping, Runnable press) {}
    private static final List<Binding> BINDINGS = List.of(
            new Binding(AimKey.AIM_KEY, () -> AimKey.onAimControllerPress(true)),
            new Binding(CrawlKey.CRAWL_KEY, () -> CrawlKey.onCrawlControllerPress(true)),
            new Binding(ReloadKey.RELOAD_KEY, () -> ReloadKey.onReloadControllerPress(true)),
            new Binding(InspectKey.INSPECT_KEY, () -> InspectKey.onInspectControllerPress(true)),
            new Binding(FireSelectKey.FIRE_SELECT_KEY, FireSelectKey::doFireSelectLogic),
            new Binding(MeleeKey.MELEE_KEY, MeleeKey::doMeleeLogic),
            new Binding(ZoomKey.ZOOM_KEY, ZoomKey::doZoomLogic),
            new Binding(InteractKey.INTERACT_KEY, () -> InteractKey.doInteractLogic(false)),
            new Binding(RefitKey.REFIT_KEY, RefitKey::onRefitPress),
            new Binding(ConfigKey.OPEN_CONFIG_KEY, ConfigKey::onOpenConfig),
            new Binding(VIEW_TUNING_KEY, () -> ViewTuningScreen.open(null)));

    // 键位登记由 ClientSetupEvent#onRegisterKeys（RegisterKeyMappingsEvent）统一完成：
    // 本类只负责把 NeoForge 的键盘/鼠标边沿事件分发到各键位逻辑。

    /** 键盘边沿：每个边沿只分发一次。 */
    public static void onKey(InputEvent.Key event) {
        dispatch(InputConstants.Type.KEYSYM.getOrCreate(event.getKey()), event.getAction());
    }

    /** 鼠标边沿（按下/松开生效之后）。 */
    public static void onMouseButtonPost(InputEvent.MouseButton.Post event) {
        dispatch(InputConstants.Type.MOUSE.getOrCreate(event.getButton()), event.getAction());
    }

    /** 改枪界面里再按一次改枪键/鼠标键：先关界面，并吞掉这次点击。 */
    public static void onMouseButtonPre(InputEvent.MouseButton.Pre event) {
        if (event.getAction() == GLFW.GLFW_PRESS
                && closeRefit(InputConstants.Type.MOUSE.getOrCreate(event.getButton()))) {
            event.setCanceled(true);
        }
    }

    private static boolean matches(KeyMapping mapping, InputConstants.Key key) {
        return !mapping.isUnbound() && mapping.matches(key);
    }

    private static boolean closeRefit(InputConstants.Key key) {
        var mc = Minecraft.getInstance();
        if (matches(RefitKey.REFIT_KEY, key) && mc.isWindowActive() && mc.gui.overlay() == null
                && mc.gui.screen() instanceof GunRefitScreen screen) {
            screen.onClose();
            return true;
        }
        return false;
    }

    private static void dispatch(InputConstants.Key key, int action) {
        if (action == GLFW.GLFW_RELEASE) {
            if (matches(AimKey.AIM_KEY, key)) AimKey.onAimControllerPress(false);
            if (matches(CrawlKey.CRAWL_KEY, key)) CrawlKey.releaseIfNotHeld();
            return;
        }
        if (action != GLFW.GLFW_PRESS || closeRefit(key) || !isInGame()) return;
        var mc = Minecraft.getInstance();
        if (matches(mc.options.keyUse, key)) DisplayCaseLockHint.onEmptyHandUse(mc);
        if (matches(UNLOAD_KEY, key) || (matches(ReloadKey.RELOAD_KEY, key)
                && (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), InputConstants.KEY_LALT)
                || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), InputConstants.KEY_RALT)))) {
            var player = Minecraft.getInstance().player;
            if (player != null && !player.isSpectator() && IGun.mainHandHoldGun(player))
                IClientPlayerGunOperator.fromLocalPlayer(player).unloadAmmo();
            return; // Do not fall through to reload, even if unloading was rejected.
        }
        for (Binding binding : BINDINGS) {
            if (!isInGame()) break; // An earlier binding may have opened a GUI.
            if (matches(binding.mapping, key)) binding.press.run();
        }
    }
    private GunInputHandler() {}
}
