package com.tacz.guns.entity.shooter;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.api.item.ammo.AmmoSource;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.config.sync.SyncConfig;
import com.tacz.guns.network.NetworkHandler;
import net.neoforged.neoforge.common.NeoForge;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Production chambering and source registry against game doubles, including the legacy void hook. */
public final class ServerAmmoChamberTest {
    private static final Map<LivingEntity, Source> SOURCES = new IdentityHashMap<>();

    private static final class Source implements AmmoSource {
        int result, calls;
        boolean available = true;
        Runnable duringConsume, duringAvailability;
        @Override public boolean hasAmmo(LivingEntity shooter, ItemStack gun) {
            if (duringAvailability != null) duringAvailability.run();
            return available;
        }
        @Override public int consumeAmmo(LivingEntity shooter, ItemStack gun, int requested) {
            calls++;
            Runnable callback = duringConsume;
            duringConsume = null;
            if (callback != null) callback.run();
            return result;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Operator implements IGunOperator {
        final ShooterDataHolder data;
        boolean checkAmmo = true;
        Operator(ShooterDataHolder data) { this.data = data; }
        @Override public ShooterDataHolder getDataHolder() { return data; }
        @Override public boolean needCheckAmmo() { return checkAmmo; }
    }

    private static final class Gun extends AbstractGunItem {
        boolean chamber, dummy;
        int dummyTaken, shots;
        @Override public Identifier getGunId(ItemStack stack) { return new Identifier("fixture:gun"); }
        @Override public FireMode getFireMode(ItemStack stack) { return FireMode.SEMI; }
        @Override public boolean hasBulletInBarrel(ItemStack stack) { return chamber; }
        @Override public boolean useInventoryAmmo(ItemStack stack) { return true; }
        @Override public boolean hasInventoryAmmo(LivingEntity owner, ItemStack stack, boolean check) {
            return !check || dummy || AmmoSourceRegistry.hasAmmo(owner, stack);
        }
        @Override public int getCurrentAmmoCount(ItemStack stack) { return 0; }
        @Override public boolean isOverheatLocked(ItemStack stack) { return false; }
        @Override public void reduceCurrentAmmoCount(ItemStack stack) { }
        @Override public void setBulletInBarrel(ItemStack stack, boolean value) { chamber = value; }
        @Override public boolean useDummyAmmo(ItemStack stack) { return dummy; }
        @Override public int findAndExtractDummyAmmo(ItemStack stack, int count) { return dummyTaken; }
        @Override public void shoot(ShooterDataHolder data, ItemStack stack, Supplier<Float> pitch,
                                    Supplier<Float> yaw, LivingEntity shooter) { shots++; }
    }

    private static class Fixture {
        final LivingEntity player = new LivingEntity();
        final ShooterDataHolder data = new ShooterDataHolder();
        final Operator operator = new Operator(data);
        final Gun gun = new Gun();
        final Source source = new Source();
        final ItemStack stack = new ItemStack(gun);
        final LivingEntityShoot shoot;
        Fixture() { this(false); }
        Fixture(boolean legacyOverride) {
            player.operator = operator;
            SOURCES.put(player, source);
            player.mainHand = stack;
            data.setCurrentGunItem(() -> stack);
            shoot = legacyOverride ? new LivingEntityShoot(player, data, new LivingEntityDrawGun()) {
                @Override public void consumeAmmoFromPlayer(int count, ItemStack item, boolean need) { }
            } : new LivingEntityShoot(player, data, new LivingEntityDrawGun());
        }
        ShootResult fire() { return shoot.shoot(() -> 0f, () -> 0f, 1000); }
    }

    public static void main(String[] args) {
        SyncConfig.SERVER_SHOOT_COOLDOWN_V.value = false;
        SyncConfig.SERVER_SHOOT_NETWORK_V.value = false;
        TimelessAPI.INDEX.data.bolt = Bolt.CLOSED_BOLT;
        AmmoSourceRegistry.register((entity, stack) -> SOURCES.get(entity));
        Fixture denied = new Fixture();
        check(denied.fire() == ShootResult.NO_AMMO && !denied.gun.chamber && denied.gun.shots == 0
                        && !denied.data.hasRecordedShot() && denied.source.calls == 1,
                "a source that rejects extraction must not fabricate a chambered round or a shot");

        Fixture accepted = new Fixture(); accepted.source.result = 1;
        check(accepted.fire() == ShootResult.SUCCESS && accepted.gun.chamber && accepted.gun.shots == 1
                        && accepted.source.calls == 1,
                "a successful source extraction chambers and shoots normally");

        Fixture creative = new Fixture(); creative.operator.checkAmmo = false;
        check(creative.fire() == ShootResult.SUCCESS && creative.gun.chamber && creative.source.calls == 0,
                "no-consumption creative behavior remains unchanged");

        Fixture dummy = new Fixture(); dummy.gun.dummy = true; dummy.gun.dummyTaken = 0;
        check(dummy.fire() == ShootResult.NO_AMMO && !dummy.gun.chamber && dummy.source.calls == 0,
                "a failed dummy extraction cannot fabricate ammunition");
        dummy.gun.dummyTaken = 1;
        check(dummy.fire() == ShootResult.SUCCESS && dummy.gun.chamber, "dummy extraction still works");

        Fixture legacy = new Fixture(true);
        check(legacy.fire() == ShootResult.SUCCESS && legacy.gun.chamber,
                "old void-hook overrides without a result retain their prior behavior");

        Fixture duringAvailability = new Fixture(); duringAvailability.source.result = 1;
        duringAvailability.source.duringAvailability = () -> {
            duringAvailability.data.initialData();
            ItemStack replacement = new ItemStack(new Gun());
            duringAvailability.player.mainHand = replacement;
            duringAvailability.data.setCurrentGunItem(() -> replacement);
        };
        int messages = NetworkHandler.shots;
        check(duringAvailability.fire() == ShootResult.UNKNOWN_FAIL && duringAvailability.source.calls == 0
                        && !duringAvailability.gun.chamber && duringAvailability.gun.shots == 0
                        && NetworkHandler.shots == messages,
                "redraw during source availability cannot consume, chamber, shoot, or notify");

        Fixture duringDebit = new Fixture(); duringDebit.source.result = 1;
        duringDebit.source.duringConsume = () -> {
            duringDebit.data.initialData();
            ItemStack replacement = new ItemStack(new Gun());
            duringDebit.player.mainHand = replacement;
            duringDebit.data.setCurrentGunItem(() -> replacement);
        };
        messages = NetworkHandler.shots;
        check(duringDebit.fire() == ShootResult.UNKNOWN_FAIL && duringDebit.source.calls == 1
                        && !duringDebit.gun.chamber && duringDebit.gun.shots == 0
                        && !duringDebit.data.hasRecordedShot() && NetworkHandler.shots == messages,
                "redraw during committed debit must not chamber or fire a stale shot");
        // A custom source may have committed the debit already and may refuse a refund.

        Fixture duringEvent = new Fixture(); duringEvent.source.result = 1;
        NeoForge.EVENT_BUS.beforeShoot = () -> {
            duringEvent.data.initialData();
            ItemStack replacement = new ItemStack(new Gun());
            duringEvent.player.mainHand = replacement;
            duringEvent.data.setCurrentGunItem(() -> replacement);
        };
        messages = NetworkHandler.shots;
        check(duringEvent.fire() == ShootResult.UNKNOWN_FAIL && duringEvent.gun.chamber
                        && duringEvent.gun.shots == 0 && !duringEvent.data.hasRecordedShot()
                        && NetworkHandler.shots == messages,
                "redraw in pre-shoot event cannot record, invoke or announce the old shot");
        NeoForge.EVENT_BUS.beforeShoot = null;

        Fixture nested = new Fixture();
        nested.source.duringConsume = () -> {
            nested.source.result = 1;
            check(nested.shoot.consumeAmmoForChamber(nested.stack, true),
                    "nested extraction has its own successful result");
            nested.source.result = 0;
        };
        check(!nested.shoot.consumeAmmoForChamber(nested.stack, true) && nested.source.calls == 2,
                "nested extraction cannot overwrite the outer failed result");
        nested.source.duringConsume = () -> { throw new IllegalStateException("fixture"); };
        try {
            nested.shoot.consumeAmmoForChamber(nested.stack, true);
            throw new AssertionError("fixture failure must propagate");
        } catch (IllegalStateException expected) {
            check(expected.getMessage().equals("fixture"), "original extraction failure propagates");
        }
        nested.source.result = 1;
        check(nested.shoot.consumeAmmoForChamber(nested.stack, true),
                "an exception restores the previous probe for the next action");
        System.out.println("Production server closed-bolt ammo settlement passed against stubs");
    }
}
