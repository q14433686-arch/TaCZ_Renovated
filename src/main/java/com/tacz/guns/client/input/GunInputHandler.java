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
import java.util.List;
import static com.tacz.guns.util.InputExtraCheck.isInGame;

/** Both device events carry the native 26.3 physical key; dispatch each edge exactly once. */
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

    // 键位登记改由 ClientSetupEvent#onRegisterKeys（RegisterKeyMappingsEvent）统一完成：
    // 本类只负责把 NeoForge 的键盘/鼠标边沿事件分发到各键位逻辑。

    /** 键盘边沿：每个边沿只分发一次。 */
    public static void onKey(InputEvent.Key event) {
        dispatchKey(event.getKey(), event.getScanCode(), event.getModifiers(), event.getAction());
    }

    /** 鼠标边沿（按下/松开生效之后）。 */
    public static void onMouseButtonPost(InputEvent.MouseButton.Post event) {
        dispatchMouse(event.getButton(), event.getModifiers(), event.getAction());
    }

    /** 改枪界面里再按一次改枪键/鼠标键：先关界面，并吞掉这次点击。 */
    public static void onMouseButtonPre(InputEvent.MouseButton.Pre event) {
        if (event.getAction() == InputConstants.PRESS
                && closeRefitMouse(event.getButton(), event.getModifiers())) {
            event.setCanceled(true);
        }
    }

    private static boolean matchesKey(KeyMapping mapping, int key, int scanCode, int modifiers) {
        return !mapping.isUnbound() && mapping.matches(new net.minecraft.client.input.KeyEvent(key, scanCode, modifiers));
    }

    private static boolean matchesMouse(KeyMapping mapping, int button, int modifiers) {
        return !mapping.isUnbound() && mapping.matchesMouse(new net.minecraft.client.input.MouseButtonEvent(0.0, 0.0,
                new net.minecraft.client.input.MouseButtonInfo(button, modifiers)));
    }

    private static boolean closeRefitKey(int key, int scanCode, int modifiers) {
        var mc = Minecraft.getInstance();
        if (matchesKey(RefitKey.REFIT_KEY, key, scanCode, modifiers) && mc.isWindowActive()
                && mc.screen instanceof GunRefitScreen screen) {
            screen.onClose();
            return true;
        }
        return false;
    }

    private static boolean closeRefitMouse(int button, int modifiers) {
        var mc = Minecraft.getInstance();
        if (matchesMouse(RefitKey.REFIT_KEY, button, modifiers) && mc.isWindowActive()
                && mc.screen instanceof GunRefitScreen screen) {
            screen.onClose();
            return true;
        }
        return false;
    }

    private static void dispatchKey(int key, int scanCode, int modifiers, int action) {
        if (action == InputConstants.RELEASE) {
            if (matchesKey(AimKey.AIM_KEY, key, scanCode, modifiers)) AimKey.onAimControllerPress(false);
            if (matchesKey(CrawlKey.CRAWL_KEY, key, scanCode, modifiers)) CrawlKey.releaseIfNotHeld();
            return;
        }
        if (action != InputConstants.PRESS || closeRefitKey(key, scanCode, modifiers) || !isInGame()) return;
        var mc = Minecraft.getInstance();
        if (matchesKey(mc.options.keyUse, key, scanCode, modifiers)) DisplayCaseLockHint.onEmptyHandUse(mc);
        if (matchesKey(UNLOAD_KEY, key, scanCode, modifiers) || (matchesKey(ReloadKey.RELOAD_KEY, key, scanCode, modifiers)
                && (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), InputConstants.KEY_LALT) || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), InputConstants.KEY_RALT)))) {
            var player = Minecraft.getInstance().player;
            if (player != null && !player.isSpectator() && IGun.mainHandHoldGun(player))
                IClientPlayerGunOperator.fromLocalPlayer(player).unloadAmmo();
            return; // Do not fall through to reload, even if unloading was rejected.
        }
        for (Binding binding : BINDINGS) {
            if (!isInGame()) break; // An earlier binding may have opened a GUI.
            if (matchesKey(binding.mapping, key, scanCode, modifiers)) binding.press.run();
        }
    }

    private static void dispatchMouse(int button, int modifiers, int action) {
        if (action == InputConstants.RELEASE) {
            if (matchesMouse(AimKey.AIM_KEY, button, modifiers)) AimKey.onAimControllerPress(false);
            if (matchesMouse(CrawlKey.CRAWL_KEY, button, modifiers)) CrawlKey.releaseIfNotHeld();
            return;
        }
        if (action != InputConstants.PRESS || closeRefitMouse(button, modifiers) || !isInGame()) return;
        var mc = Minecraft.getInstance();
        if (matchesMouse(mc.options.keyUse, button, modifiers)) DisplayCaseLockHint.onEmptyHandUse(mc);
        for (Binding binding : BINDINGS) {
            if (!isInGame()) break;
            if (matchesMouse(binding.mapping, button, modifiers)) binding.press.run();
        }
    }
    private GunInputHandler() {}
}
