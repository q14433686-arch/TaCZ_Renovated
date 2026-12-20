package com.tacz.guns.entity.shooter;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import java.util.function.Supplier;

/** Exercises the production server unload action's full state/identity gate. */
public final class ServerUnloadGateTest {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static final class Gun extends AbstractGunItem {
        int calls; boolean inventoryFeed;
        public Identifier getGunId(ItemStack item) { return new Identifier("test:gun"); }
        public FireMode getFireMode(ItemStack item) { return FireMode.SEMI; }
        public boolean hasBulletInBarrel(ItemStack item) { return false; }
        public boolean useInventoryAmmo(ItemStack item) { return inventoryFeed; }
        public boolean hasInventoryAmmo(LivingEntity e, ItemStack item, boolean check) { return false; }
        public int getCurrentAmmoCount(ItemStack item) { return 1; }
        public boolean isOverheatLocked(ItemStack item) { return false; }
        public void reduceCurrentAmmoCount(ItemStack item) { }
        public void setBulletInBarrel(ItemStack item, boolean value) { }
        public void shoot(ShooterDataHolder d, ItemStack item, Supplier<Float> p, Supplier<Float> y, LivingEntity e) { }
        public boolean useDummyAmmo(ItemStack item) { return false; }
        public int findAndExtractDummyAmmo(ItemStack item, int count) { return 0; }
        @Override public void unloadAmmo(ShooterDataHolder data, ItemStack item, LivingEntity shooter) { calls++; }
    }
    private static final class Shoot extends LivingEntityShoot {
        long cooldown;
        Shoot(LivingEntity player, ShooterDataHolder data, LivingEntityDrawGun draw) { super(player, data, draw); }
        @Override public long getShootCoolDown() { return cooldown; }
    }
    public static void main(String[] args) {
        LivingEntity player = new LivingEntity(); ShooterDataHolder data = new ShooterDataHolder();
        Gun gun = new Gun(); ItemStack stack = new ItemStack(gun); player.mainHand = stack;
        data.setCurrentGunItem(() -> stack);
        LivingEntityDrawGun draw = new LivingEntityDrawGun(); Shoot shoot = new Shoot(player, data, draw);
        LivingEntityMelee melee = new LivingEntityMelee();
        LivingEntityUnload action = new LivingEntityUnload(player, data, draw, shoot, melee);
        TimelessAPI.available = true; TimelessAPI.INDEX.unloadAllowed = true;
        action.unloadAmmo(); check(gun.calls == 1, "ready main-hand gun invokes unload");
        data.setCurrentGunItem(() -> player.mainHand);
        player.mainHand = new ItemStack(gun);
        action.unloadAmmo();
        check(gun.calls == 1, "a dynamic supplier cannot authorize an undrawn same-ID replacement");
        player.mainHand = stack;
        data.setCurrentGunItem(() -> stack);
        player.world.client = true; action.unloadAmmo(); player.world.client = false;
        player.alive = false; action.unloadAmmo(); player.alive = true;
        player.spectator = true; action.unloadAmmo(); player.spectator = false;
        data.currentGunItem = null; action.unloadAmmo(); data.currentGunItem = () -> stack;
        data.reloadStateType = ReloadState.StateType.EMPTY_RELOAD_FEEDING; action.unloadAmmo();
        data.reloadStateType = ReloadState.StateType.NOT_RELOADING;
        data.isBolting = true; action.unloadAmmo(); data.isBolting = false;
        data.meleePrepTickCount = 0; action.unloadAmmo(); data.meleePrepTickCount = -1;
        draw.cooldown = 1; action.unloadAmmo(); draw.cooldown = 0;
        shoot.cooldown = 1; action.unloadAmmo(); shoot.cooldown = 0;
        melee.cooldown = 1; action.unloadAmmo(); melee.cooldown = 0;
        data.isAiming = true; action.unloadAmmo(); data.isAiming = false;
        data.aimingProgress = .1f; action.unloadAmmo(); data.aimingProgress = 0;
        data.sprintTimeS = .1f; action.unloadAmmo(); data.sprintTimeS = 0;
        player.setSprinting(true); action.unloadAmmo(); player.setSprinting(false);
        data.currentGunItem = () -> new ItemStack(gun); action.unloadAmmo(); data.currentGunItem = () -> stack;
        player.mainHand = ItemStack.EMPTY; action.unloadAmmo(); player.mainHand = stack;
        gun.inventoryFeed = true; action.unloadAmmo(); gun.inventoryFeed = false;
        TimelessAPI.available = false; action.unloadAmmo(); TimelessAPI.available = true;
        TimelessAPI.INDEX.unloadAllowed = false; action.unloadAmmo(); TimelessAPI.INDEX.unloadAllowed = true;
        check(gun.calls == 1, "every blocked state, stale stack and unsupported feed rejects server-side");
        action.unloadAmmo(); check(gun.calls == 2, "unblocked action works after rejected attempts");
        System.out.println("Production server quick-unload state and identity gates passed against stubs");
    }
}
