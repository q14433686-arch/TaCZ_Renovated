package com.tacz.guns.entity.shooter;

import com.tacz.guns.api.LogicalSide;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.event.common.GunFinishReloadEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.network.message.event.ServerMessageGunActionPost;
import com.tacz.guns.network.message.event.ServerMessageGunReload;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class LivingEntityReload {
    private final LivingEntity shooter;
    private final ShooterDataHolder data;
    private final LivingEntityDrawGun draw;
    private final LivingEntityShoot shoot;

    public LivingEntityReload(LivingEntity shooter, ShooterDataHolder data, LivingEntityDrawGun draw, LivingEntityShoot shoot) {
        this.shooter = shooter;
        this.data = data;
        this.draw = draw;
        this.shoot = shoot;
    }

    public void reload() {
        if (data.currentGunItem == null) {
            return;
        }
        ItemStack currentGunItem = data.currentGunItem.get();
        if (!(currentGunItem.getItem() instanceof AbstractGunItem gunItem)) {
            return;
        }
        Identifier gunId = gunItem.getGunId(currentGunItem);
        TimelessAPI.getCommonGunIndex(gunId)
                .ifPresent(gunIndex -> reloadWithIndex(gunItem, currentGunItem, gunIndex));
    }

    /**
     * Stable server-side reload hook after the gun index has been resolved.
     */
    protected void reloadWithIndex(AbstractGunItem gunItem, ItemStack currentGunItem, CommonGunIndex gunIndex) {
        final long generation = data.drawGeneration();
        final Identifier gunId = gunItem.getGunId(currentGunItem);
        // 检查是否为背包直读
        if (gunItem.useInventoryAmmo(currentGunItem)) {
            return;
        }
        // 检查换弹是否还未完成
        if (data.reloadStateType.isReloading()) {
            return;
        }
        // 检查是否正在开火冷却
        if (shoot.getShootCoolDown() != 0) {
            return;
        }
        // 检查是否在切枪
        if (draw.getDrawCoolDown() != 0) {
            return;
        }
        // 检查是否在拉栓
        if (data.isBolting) {
            return;
        }
        // 检查弹药
        if (IGunOperator.fromLivingEntity(shooter).needCheckAmmo() && !gunItem.canReload(shooter, currentGunItem)) {
            return;
        }
        // Both external ammo providers and event listeners can synchronously redraw.
        if (!sameDraw(currentGunItem, gunItem, gunId, generation)) return;
        // 触发装弹事件
        GunReloadEvent gunReloadEvent = new GunReloadEvent(shooter, currentGunItem, LogicalSide.SERVER);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(gunReloadEvent);
        if (gunReloadEvent.isCanceled() || !sameDraw(currentGunItem, gunItem, gunId, generation)) {
            return;
        }
        NetworkHandler.sendToTrackingEntity(new ServerMessageGunReload(shooter.getId(), currentGunItem), shooter);
        Bolt boltType = gunIndex.getGunData().getBolt();
        int ammoCount = gunItem.getCurrentAmmoCount(currentGunItem) + (gunItem.hasBulletInBarrel(currentGunItem) && boltType != Bolt.OPEN_BOLT ? 1 : 0);
        if (ammoCount <= 0) {
            // 初始化空仓换弹的 tick 的状态
            data.reloadStateType = ReloadState.StateType.EMPTY_RELOAD_FEEDING;
        } else {
            // 初始化战术换弹的 tick 的状态
            data.reloadStateType = ReloadState.StateType.TACTICAL_RELOAD_FEEDING;
        }
        data.reloadTimestamp = System.currentTimeMillis();
        // 调用枪械逻辑。A hook may have started a different draw before returning.
        boolean accepted = gunItem.startReload(data, currentGunItem, shooter);
        if (!sameDraw(currentGunItem, gunItem, gunId, generation)) {
            if (generation == data.drawGeneration() && !data.gunScriptFailed) data.cancelGunScriptState();
            return;
        }
        if (data.reloadTimestamp == -1 || !data.reloadStateType.isReloading()) return;
        if (!accepted) {
            data.reloadStateType = ReloadState.StateType.NOT_RELOADING;
            data.reloadTimestamp = -1;
        } else if (gunIndex.getGunData().isForceAimExitOnReload()) {
            data.isAiming = false;
        }
    }

    private boolean sameDraw(ItemStack stack, AbstractGunItem gun, Identifier gunId, long generation) {
        return generation == data.drawGeneration() && !data.gunScriptFailed && data.isDrawnGunItem(stack)
                && data.currentGunItem != null && data.currentGunItem.get() == stack && shooter.getMainHandItem() == stack
                && !stack.isEmpty() && stack.getItem() == gun && gunId != null
                && gunId.equals(data.currentGunId) && gunId.equals(gun.getGunId(stack));
    }

    public void cancelReload() {
        if (data.currentGunItem == null) {
            return;
        }
        ItemStack currentGunItem = data.currentGunItem.get();
        if (!(currentGunItem.getItem() instanceof AbstractGunItem gunItem)) {
            return;
        }
        // 检查是否在换弹
        if (!data.reloadStateType.isReloading()) {
            return;
        }
        gunItem.interruptReload(data, currentGunItem, shooter);
    }

    public ReloadState tickReloadState() {
        ReloadState result = new ReloadState();
        // 如果没有在换弹，直接返回
        if (data.reloadTimestamp == -1) {
            return result;
        }
        ItemStack held = data.currentGunItem == null ? null : data.currentGunItem.get();
        boolean finished = false;
        if (held != null && held.getItem() instanceof AbstractGunItem gun
                && TimelessAPI.getCommonGunIndex(gun.getGunId(held)).isPresent()) {
            long generation = data.drawGeneration();
            result = gun.tickReload(data, held, shooter);
            // A callback may abort this reload or start another draw. Never install its
            // stale result over the replacement draw, or announce an interruption as success.
            if (generation != data.drawGeneration() || data.gunScriptFailed || data.reloadTimestamp == -1) {
                return new ReloadState();
            }
            if (!sameDraw(held, gun, gun.getGunId(held), generation)) {
                data.cancelGunScriptState();
                return new ReloadState();
            }
            finished = data.reloadStateType.isReloading() && !result.getStateType().isReloading();
        }
        // 将 tick 的结果保存到 data holder
        data.reloadStateType = result.getStateType();
        if (!result.getStateType().isReloading()) {
            data.reloadTimestamp = -1;
        }
        if (finished) {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new GunFinishReloadEvent(shooter, held, LogicalSide.SERVER));
            ServerMessageGunActionPost.notifyClients(ServerMessageGunActionPost.Kind.FINISH_RELOAD, shooter, held);
        }
        return result;
    }
}
