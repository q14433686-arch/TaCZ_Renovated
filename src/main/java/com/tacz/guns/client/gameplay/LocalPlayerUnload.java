package com.tacz.guns.client.gameplay;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.client.animation.statemachine.GunAnimationConstant;
import com.tacz.guns.client.event.ClientGunTimeLifecycle;
import com.tacz.guns.client.sound.SoundPlayManager;
import com.tacz.guns.network.message.ClientMessagePlayerUnloadGun;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;

/** Local prediction and UX; the server validates and performs the actual unload. */
public class LocalPlayerUnload {
    private final LocalPlayerDataHolder data;
    private final LocalPlayer player;

    public LocalPlayerUnload(LocalPlayerDataHolder data, LocalPlayer player) {
        this.data = data;
        this.player = player;
    }

    public void unloadAmmo() {
        Minecraft client = Minecraft.getInstance();
        if (client.player != player || client.level == null || client.isPaused() || ClientGunTimeLifecycle.isWorldEnding(client)) {
            return;
        }
        Object connection = client.getConnection();
        if (!(connection instanceof ICommonPacketListener listener) || !listener.hasChannel(ClientMessagePlayerUnloadGun.TYPE)) {
            show("message.tacz.unload.server_unsupported");
            return;
        }
        if (isLocallyBlocked()) {
            show("message.tacz.unload.cannot");
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof AbstractGunItem gun)) {
            show("message.tacz.unload.cannot");
            return;
        }
        IGunOperator operator = IGunOperator.fromLivingEntity(player);
        if (isSyncBlocked(operator)) {
            show("message.tacz.unload.cannot");
            return;
        }
        var gunId = gun.getGunId(stack);
        var index = TimelessAPI.getCommonGunIndex(gunId).orElse(null);
        if (index == null) {
            show("message.tacz.unload.cannot");
            return;
        }
        if (!index.canUnloadAmmo() || gun.useInventoryAmmo(stack)) {
            show("message.tacz.unload.unsupported");
            return;
        }
        if (gun.getCurrentAmmoCount(stack) <= 0
                && (index.getGunData().getBolt() == Bolt.OPEN_BOLT || !gun.hasBulletInBarrel(stack))) {
            show("message.tacz.unload.no_ammo");
            return;
        }

        data.lockState();
        data.autoReloadSuppressed = true;
        data.chargeProgress = 0;
        TimelessAPI.getGunDisplay(stack).ifPresent(display -> {
            SoundPlayManager.stopPlayGunSound();
            var machine = display.getAnimationStateMachine();
            if (machine != null) {
                machine.trigger(GunAnimationConstant.INPUT_INSPECT_BREAK_OUT);
            }
        });
        if (client.gameMode != null) {
            client.gameMode.ensureHasSentCarriedItem();
        }
        ClientPacketDistributor.sendToServer(new ClientMessagePlayerUnloadGun(player.getInventory().getSelectedSlot(), gunId));
    }

    private void show(String message) {
        player.displayClientMessage(Component.translatable(message), false);
    }

    private boolean isSyncBlocked(IGunOperator operator) {
        return operator.getSynReloadState().getStateType().isReloading() || operator.getSynIsBolting()
                || operator.getSynShootCoolDown() != 0 || operator.getSynDrawCoolDown() != 0
                || operator.getSynMeleeCoolDown() != 0 || operator.getSynSprintTime() > 0
                || operator.getSynIsAiming() || operator.getSynAimingProgress() > 0
                || IClientPlayerGunOperator.fromLocalPlayer(player).getClientShootCoolDown() > 0;
    }

    private boolean isLocallyBlocked() {
        return !player.isAlive() || player.isSpectator() || data.clientStateLock
                || data.isCharging || data.isBolting || data.clientBoltStarting || data.clientReloadStarting
                || !data.isShootRecorded || data.hasPendingShoot()
                || data.clientIsAiming || data.clientAimingProgress > 0 || player.isSprinting();
    }
}
