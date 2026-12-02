package com.tacz.guns.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.config.client.KeyConfig;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.lwjgl.glfw.GLFW;

import static com.tacz.guns.util.InputExtraCheck.isInGame;

public class ReloadKey {
    public static final KeyMapping RELOAD_KEY = new KeyMapping("key.tacz.reload.desc",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, TaCZKeyCategory.TACZ);
    public static final KeyMapping UNLOAD_KEY = new KeyMapping("key.tacz.unload.desc",
            InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), TaCZKeyCategory.TACZ);

    public static void onReloadPress(InputEvent.Key event) {
        if (event.getAction() != GLFW.GLFW_PRESS || !isInGame()) {
            return;
        }
        var key = new net.minecraft.client.input.KeyEvent(event.getKey(), event.getScanCode(), event.getModifiers());
        press(UNLOAD_KEY.matches(key), RELOAD_KEY.matches(key), event.getModifiers());
    }

    public static void onMousePress(InputEvent.MouseButton.Post event) {
        if (event.getAction() != GLFW.GLFW_PRESS || !isInGame()) {
            return;
        }
        var key = new net.minecraft.client.input.MouseButtonEvent(0.0, 0.0,
                new net.minecraft.client.input.MouseButtonInfo(event.getButton(), event.getModifiers()));
        press(UNLOAD_KEY.matchesMouse(key), RELOAD_KEY.matchesMouse(key), event.getModifiers());
    }

    private static void press(boolean unload, boolean reload, int modifiers) {
        if (!unload && !reload) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || !IGun.mainHandHoldGun(player)) {
            return;
        }
        if (unload || (modifiers & GLFW.GLFW_MOD_ALT) != 0) {
            // Never fall through to reload if the unload was rejected.
            IClientPlayerGunOperator.fromLocalPlayer(player).unloadAmmo();
        } else {
            onReloadControllerPress(true);
        }
    }

    public static boolean onReloadControllerPress(boolean isPress) {
        if (!isInGame() || !isPress) {
            return false;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) {
            return false;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof IGun gun && !gun.useInventoryAmmo(stack)) {
            IClientPlayerGunOperator.fromLocalPlayer(player).reload();
            return true;
        }
        return false;
    }

    public static void autoReload(PlayerTickEvent.Pre event) {
        if (!event.getEntity().level().isClientSide() || !KeyConfig.AUTO_RELOAD.get()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || event.getEntity() != player || player.isSpectator() || player.tickCount % 5 != 0) {
            return;
        }
        IClientPlayerGunOperator operator = IClientPlayerGunOperator.fromLocalPlayer(player);
        if (operator.getDataHolder().autoReloadSuppressed) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof IGun gun && !gun.useInventoryAmmo(stack)) {
            boolean chamberedBolt = TimelessAPI.getCommonGunIndex(gun.getGunId(stack))
                    .map(index -> index.getGunData().getBolt() != Bolt.OPEN_BOLT).orElse(false);
            long loaded = Math.max(0L, gun.getCurrentAmmoCount(stack))
                    + (gun.hasBulletInBarrel(stack) && chamberedBolt ? 1L : 0L);
            if (loaded == 0) {
                operator.reload();
            }
        }
    }
}
