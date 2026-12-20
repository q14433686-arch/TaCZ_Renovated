package com.tacz.guns.entity.shooter;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.network.message.event.ServerMessageGunActionPost;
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
        public Identifier getGunId(ItemStack item) { return new Identifier("test:gun"); }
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
        @Override public boolean startReload(ShooterDataHolder data, ItemStack item, LivingEntity shooter) { return startReload; }
        @Override public boolean startBolt(ShooterDataHolder data, ItemStack item, LivingEntity shooter) { return startBolt; }
    }
    public static void main(String[] args) {
        LivingEntity player = new LivingEntity();
        ShooterDataHolder data = new ShooterDataHolder();
        data.baseTimestamp = System.currentTimeMillis() - 10_000;
        player.operator = new Operator(data);
        Gun gun = new Gun();
        ItemStack stack = new ItemStack(gun);
        data.currentGunItem = () -> stack;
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
        data.currentGunItem = () -> null;
        aim.aim(true);
        check(data.isAiming, "a missing supplier result does not crash the aim gate");
        System.out.println("Production server aim, reload and bolt gates passed against stubs");
    }
}
