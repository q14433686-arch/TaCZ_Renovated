package com.tacz.guns.entity.shooter;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.network.message.event.ServerMessageGunActionPost;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;

import java.util.function.Supplier;

/** Executes production authoritative aim/reload/bolt decisions against game doubles. */
public final class ServerAimGateTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static final class Operator implements IGunOperator {
        final ShooterDataHolder data;
        Operator(ShooterDataHolder data) { this.data = data; }
        public ShooterDataHolder getDataHolder() { return data; }
        public boolean needCheckAmmo() { return true; }
    }
    private static final class Gun extends AbstractGunItem {
        boolean startReload = true, startBolt = true;
        Identifier id = new Identifier("test:gun");
        Runnable tickHook, canReloadHook, startReloadHook, startBoltHook, tickBoltHook;
        public Identifier getGunId(ItemStack item) { return id; }
        public FireMode getFireMode(ItemStack item) { return FireMode.SEMI; }
        public boolean hasBulletInBarrel(ItemStack item) { return false; }
        public boolean useInventoryAmmo(ItemStack item) { return false; }
        public boolean hasInventoryAmmo(LivingEntity e, ItemStack item, boolean check) { return true; }
        public int getCurrentAmmoCount(ItemStack item) { return 10; }
        public boolean isOverheatLocked(ItemStack item) { return false; }
        public void reduceCurrentAmmoCount(ItemStack item) { }
        public void setBulletInBarrel(ItemStack item, boolean value) { }
        public void shoot(ShooterDataHolder data, ItemStack item, Supplier<Float> pitch, Supplier<Float> yaw, LivingEntity shooter) { }
        public boolean useDummyAmmo(ItemStack item) { return false; }
        public int findAndExtractDummyAmmo(ItemStack item, int count) { return 0; }
        @Override public boolean canReload(LivingEntity shooter, ItemStack item) {
            if (canReloadHook != null) canReloadHook.run();
            return true;
        }
        @Override public boolean startReload(ShooterDataHolder data, ItemStack item, LivingEntity shooter) {
            if (startReloadHook != null) startReloadHook.run();
            return startReload;
        }
        @Override public ReloadState tickReload(ShooterDataHolder data, ItemStack item, LivingEntity shooter) {
            if (tickHook != null) tickHook.run();
            return new ReloadState();
        }
        @Override public boolean startBolt(ShooterDataHolder data, ItemStack item, LivingEntity shooter) {
            if (startBoltHook != null) startBoltHook.run();
            return startBolt;
        }
        @Override public boolean tickBolt(ShooterDataHolder data, ItemStack item, LivingEntity shooter) {
            if (tickBoltHook != null) tickBoltHook.run();
            return false;
        }
    }
    public static void main(String[] args) {
        LivingEntity player = new LivingEntity();
        ShooterDataHolder data = new ShooterDataHolder();
        data.baseTimestamp = System.currentTimeMillis() - 10_000;
        player.operator = new Operator(data);
        Gun gun = new Gun();
        ItemStack stack = new ItemStack(gun);
        player.mainHand = stack;
        data.setCurrentGunItem(() -> stack);
        GunData flags = TimelessAPI.INDEX.data;
        flags.forceReload = flags.forceBolt = false;
        flags.bolt = Bolt.MANUAL_ACTION;
        TimelessAPI.available = true;
        NeoForge.EVENT_BUS.cancelReload = false;
        LivingEntityDrawGun draw = new LivingEntityDrawGun();
        LivingEntityShoot shoot = new LivingEntityShoot(player, data, draw);
        LivingEntityAim aim = new LivingEntityAim(player, data);
        LivingEntityReload reload = new LivingEntityReload(player, data, draw, shoot);
        LivingEntityBolt bolt = new LivingEntityBolt(data, player, draw, shoot);

        data.reloadStateType = ReloadState.StateType.EMPTY_RELOAD_FINISHING;
        data.isBolting = true;
        aim.aim(true);
        check(data.isAiming, "legacy flags allow aim during both actions");
        flags.forceReload = true;
        aim.aim(true);
        check(!data.isAiming, "reload gate rejects new aim even during finishing");
        data.reloadStateType = ReloadState.StateType.NOT_RELOADING;
        aim.aim(true);
        check(data.isAiming, "reload flag does not block bolt when bolt flag is false");
        flags.forceBolt = true;
        aim.aim(true);
        check(!data.isAiming, "bolt gate rejects client aim requests");
        data.isBolting = false;
        aim.aim(true);
        check(data.isAiming, "aim returns after actions complete");

        NeoForge.EVENT_BUS.cancelReload = true;
        reload.reload();
        check(data.isAiming && !data.reloadStateType.isReloading(), "cancelled server reload leaves aim unchanged");
        NeoForge.EVENT_BUS.cancelReload = false;
        gun.startReload = false;
        reload.reload();
        check(data.isAiming && !data.reloadStateType.isReloading() && data.reloadTimestamp == -1,
                "server-rejected reload does not cancel aim");
        gun.startReload = true;
        reload.reload();
        check(!data.isAiming && data.reloadStateType.isReloading(), "accepted server reload exits aim");
        aim.aim(true);
        check(!data.isAiming, "aim request during active server reload remains rejected");
        data.reloadStateType = ReloadState.StateType.NOT_RELOADING;
        data.reloadTimestamp = -1;
        aim.aim(true);
        check(data.isAiming, "aim unlocks after reload");

        gun.startBolt = false;
        bolt.bolt();
        check(data.isAiming && !data.isBolting, "server-rejected bolt does not cancel aim");
        gun.startBolt = true;
        bolt.bolt();
        check(!data.isAiming && data.isBolting, "accepted server bolt exits aim");
        aim.aim(true);
        check(!data.isAiming, "aim request during active server bolt remains rejected");
        data.isBolting = false;
        aim.aim(true);
        check(data.isAiming, "aim unlocks after bolt");
        aim.aim(false);
        check(!data.isAiming, "explicit aim exit always works");

        // 1.2.0 finish edge: tickReloadState returns NOT_RELOADING once, so exactly one
        // GunFinishReloadEvent + one FINISH_RELOAD client notification must fire.
        player.mainHand = stack;
        data.reloadStateType = ReloadState.StateType.TACTICAL_RELOAD_FEEDING;
        data.reloadTimestamp = data.baseTimestamp;
        NeoForge.EVENT_BUS.gunFinishReloadCount = 0;
        ServerMessageGunActionPost.reset();
        reload.tickReloadState();
        check(!data.reloadStateType.isReloading() && data.reloadTimestamp == -1, "stub tick completes the reload");
        check(NeoForge.EVENT_BUS.gunFinishReloadCount == 1 && ServerMessageGunActionPost.finishReloadNotifications == 1,
                "finish edge posts the event and notifies clients exactly once");
        reload.tickReloadState();
        check(NeoForge.EVENT_BUS.gunFinishReloadCount == 1 && ServerMessageGunActionPost.finishReloadNotifications == 1,
                "idle tick after finish does not re-notify");

        // Reentrant script finishes the old reload while a new draw of the SAME stack and
        // ID is already reloading. The old return value must not reset the new action.
        data.reloadStateType = ReloadState.StateType.TACTICAL_RELOAD_FEEDING;
        data.reloadTimestamp = 100;
        gun.tickHook = () -> {
            data.initialData();
            data.setCurrentGunItem(() -> stack);
            data.reloadStateType = ReloadState.StateType.EMPTY_RELOAD_FEEDING;
            data.reloadTimestamp = 321;
        };
        ReloadState stale = reload.tickReloadState();
        check(!stale.getStateType().isReloading(), "old draw returns a neutral tick result");
        check(data.reloadStateType == ReloadState.StateType.EMPTY_RELOAD_FEEDING && data.reloadTimestamp == 321,
                "stale reload result cannot overwrite the replacement draw");
        check(NeoForge.EVENT_BUS.gunFinishReloadCount == 1 && ServerMessageGunActionPost.finishReloadNotifications == 1,
                "redraw must not announce old reload completion");

        gun.tickHook = () -> player.mainHand = new ItemStack(gun);
        data.reloadStateType = ReloadState.StateType.TACTICAL_RELOAD_FEEDING;
        data.reloadTimestamp = 400;
        reload.tickReloadState();
        check(!data.reloadStateType.isReloading() && data.reloadTimestamp == -1,
                "swapping to a different stack of the same ID cancels the old reload");
        check(NeoForge.EVENT_BUS.gunFinishReloadCount == 1 && ServerMessageGunActionPost.finishReloadNotifications == 1,
                "swapped stack does not produce a finish event");

        player.mainHand = stack;
        data.initialData(); data.setCurrentGunItem(() -> stack);
        data.reloadStateType = ReloadState.StateType.TACTICAL_RELOAD_FEEDING;
        data.reloadTimestamp = 500;
        gun.tickHook = () -> gun.id = new Identifier("test:other_gun");
        reload.tickReloadState();
        check(!data.reloadStateType.isReloading() && data.reloadTimestamp == -1,
                "gun ID mutation on the same stack cancels the old reload");
        check(NeoForge.EVENT_BUS.gunFinishReloadCount == 1 && ServerMessageGunActionPost.finishReloadNotifications == 1,
                "mutated gun ID does not produce a finish event");
        gun.id = new Identifier("test:gun");
        gun.tickHook = null;

        data.initialData(); data.setCurrentGunItem(() -> stack); player.mainHand = stack;
        int reloadNotifications = NetworkHandler.reloads;
        gun.canReloadHook = () -> {
            data.initialData(); data.setCurrentGunItem(() -> stack);
            data.reloadStateType = ReloadState.StateType.EMPTY_RELOAD_FEEDING;
            data.reloadTimestamp = 555;
        };
        reload.reload();
        check(data.reloadTimestamp == 555 && NetworkHandler.reloads == reloadNotifications,
                "redraw during ammo availability must not overwrite or notify the old reload");
        gun.canReloadHook = null;
        data.initialData(); data.setCurrentGunItem(() -> stack);
        NeoForge.EVENT_BUS.beforeReload = () -> {
            data.initialData(); data.setCurrentGunItem(() -> stack);
            data.reloadStateType = ReloadState.StateType.EMPTY_RELOAD_FEEDING;
            data.reloadTimestamp = 556;
        };
        reload.reload();
        check(data.reloadTimestamp == 556 && NetworkHandler.reloads == reloadNotifications,
                "redraw in reload event must not overwrite or notify the old reload");
        NeoForge.EVENT_BUS.beforeReload = null;

        data.initialData(); data.setCurrentGunItem(() -> stack); player.mainHand = stack;
        gun.startReload = false;
        gun.startReloadHook = () -> {
            data.initialData(); data.setCurrentGunItem(() -> stack);
            data.reloadStateType = ReloadState.StateType.EMPTY_RELOAD_FEEDING;
            data.reloadTimestamp = 12345;
            data.isAiming = true;
        };
        reload.reload();
        check(data.reloadStateType == ReloadState.StateType.EMPTY_RELOAD_FEEDING
                        && data.reloadTimestamp == 12345 && data.isAiming,
                "rejected old start_reload must not reset a reentrant replacement draw");
        gun.startReload = true;
        data.initialData(); data.setCurrentGunItem(() -> stack);
        reload.reload();
        check(data.reloadStateType == ReloadState.StateType.EMPTY_RELOAD_FEEDING
                        && data.reloadTimestamp == 12345 && data.isAiming,
                "accepted old start_reload must not change a reentrant replacement draw's aim");
        gun.startReloadHook = null;

        data.initialData(); data.setCurrentGunItem(() -> stack);
        gun.startBoltHook = () -> {
            data.initialData(); data.setCurrentGunItem(() -> stack);
            data.isBolting = false; data.isAiming = true;
        };
        bolt.bolt();
        check(!data.isBolting && data.isAiming,
                "old start_bolt must not install its result on a replacement draw");
        gun.startBoltHook = null;
        data.isBolting = true;
        gun.tickBoltHook = () -> {
            data.initialData(); data.setCurrentGunItem(() -> stack);
            data.isBolting = true;
        };
        bolt.tickBolt();
        check(data.isBolting, "old tick_bolt must not reset a replacement bolt");
        gun.tickBoltHook = null;
        data.currentGunItem = () -> null;
        aim.aim(true);
        check(data.isAiming, "a missing supplier result does not crash the aim gate");
        System.out.println("Production server aim, reload and bolt gates passed against stubs");
    }
}
