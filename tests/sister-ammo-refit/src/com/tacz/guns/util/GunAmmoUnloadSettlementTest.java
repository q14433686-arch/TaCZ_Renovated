package com.tacz.guns.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.ammo.AmmoSource;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.config.sync.SyncConfig;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Actual AbstractGunItem, source registry and unload helper against game/inventory doubles. */
public final class GunAmmoUnloadSettlementTest {
    private static final Identifier AMMO = Identifier.parse("fixture:ammo");
    private static final Map<LivingEntity, AmmoSource> SOURCES = new IdentityHashMap<>();

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Gun extends AbstractGunItem {
        int magazine, reserve, reserveLimit = Integer.MAX_VALUE;
        boolean chamber, dummy, limited;
        Gun(int magazine, boolean chamber) { super(new Item.Properties()); this.magazine = magazine; this.chamber = chamber; }
        @Override public Identifier getGunId(ItemStack stack) { return Identifier.parse("fixture:gun"); }
        @Override public int getCurrentAmmoCount(ItemStack stack) { return magazine; }
        @Override public void setCurrentAmmoCount(ItemStack stack, int count) { magazine = count; }
        @Override public boolean hasBulletInBarrel(ItemStack stack) { return chamber; }
        @Override public void setBulletInBarrel(ItemStack stack, boolean bullet) { chamber = bullet; }
        @Override public boolean useDummyAmmo(ItemStack stack) { return dummy; }
        @Override public int getDummyAmmoAmount(ItemStack stack) { return reserve; }
        @Override public void setDummyAmmoAmount(ItemStack stack, int count) { reserve = count; }
        @Override public void addDummyAmmoAmount(ItemStack stack, int count) { reserve += count; }
        @Override public boolean hasMaxDummyAmmo(ItemStack stack) { return limited; }
        @Override public int getMaxDummyAmmoAmount(ItemStack stack) { return reserveLimit; }
        @Override public ItemStack getAttachment(ItemStack stack, AttachmentType type) { return ItemStack.EMPTY; }
        @Override public void installAttachment(ItemStack stack, ItemStack attachment) { }
        @Override public void unloadAttachment(ItemStack stack, AttachmentType type) { }
        @Override public boolean startBolt(ShooterDataHolder data, ItemStack stack, LivingEntity shooter) { return true; }
        @Override public boolean tickBolt(ShooterDataHolder data, ItemStack stack, LivingEntity shooter) { return false; }
        @Override public void shoot(ShooterDataHolder data, ItemStack stack, Supplier<Float> pitch,
                                    Supplier<Float> yaw, LivingEntity shooter) { }
        @Override public boolean startReload(ShooterDataHolder data, ItemStack stack, LivingEntity shooter) { return true; }
        @Override public ReloadState tickReload(ShooterDataHolder data, ItemStack stack, LivingEntity shooter) { return new ReloadState(); }
        @Override public void interruptReload(ShooterDataHolder data, ItemStack stack, LivingEntity shooter) { }
        @Override public void fireSelect(ShooterDataHolder data, ItemStack stack) { }
        @Override public void melee(ShooterDataHolder data, LivingEntity shooter, ItemStack stack) { }
    }

    private static final class Box implements IAmmoBox {
        @Override public boolean isAmmoBoxOfGun(ItemStack gun, ItemStack box) { return AMMO.equals(box.ammoId); }
        @Override public boolean isCreative(ItemStack box) { return box.creativeBox; }
        @Override public boolean isAllTypeCreative(ItemStack box) { return box.allCreativeBox; }
        @Override public int getAmmoCount(ItemStack box) { return box.ammoCount; }
        @Override public void setAmmoCount(ItemStack box, int count) {
            if (box.borrowed) throw new AssertionError("mutated handler-owned box");
            box.ammoCount = count;
        }
        @Override public void setAmmoId(ItemStack box, Identifier id) { box.ammoId = id; }
        @Override public Identifier getAmmoId(ItemStack box) { return box.ammoId; }
        @Override public int getAmmoLevel(ItemStack box) { return box.ammoLevel; }
    }

    private static final class Source implements AmmoSource {
        int limit = Integer.MAX_VALUE, accepted, calls, reentered = -1;
        boolean recurse, fail;
        @Override public boolean hasAmmo(LivingEntity shooter, ItemStack gun) { return true; }
        @Override public int consumeAmmo(LivingEntity shooter, ItemStack gun, int requested) { return requested; }
        @Override public int returnAmmo(LivingEntity shooter, ItemStack gun, int offered) {
            calls++;
            if (fail) throw new IllegalStateException("uncommitted");
            if (recurse) reentered = ((Gun) gun.getItem()).unloadAmmo(gun, shooter, true, -1);
            int count = Math.min(limit, offered);
            accepted += count;
            return count;
        }
    }

    private static final class Fixture {
        final LivingEntity shooter;
        final Gun item;
        final ItemStack gun;
        Fixture(LivingEntity shooter, int magazine, boolean chamber) {
            TimelessAPI.gunAvailable = true;
            TimelessAPI.ammoAvailable = true;
            TimelessAPI.INDEX.data.reload.infinite = false;
            TimelessAPI.INDEX.data.reload.type = FeedType.MAGAZINE;
            TimelessAPI.INDEX.data.bolt = Bolt.CLOSED_BOLT;
            SyncConfig.AMMO_BOX_STACK_SIZE.value = 3;
            this.shooter = shooter;
            item = new Gun(magazine, chamber);
            gun = new ItemStack(item);
        }
        int unload(boolean chamber, int amount) { return item.unloadAmmo(gun, shooter, chamber, amount); }
    }

    public static void main(String[] args) {
        AmmoSourceRegistry.register((entity, gun) -> SOURCES.get(entity));

        Player basicPlayer = new Player();
        Fixture basic = new Fixture(basicPlayer, 5, true);
        check(basic.unload(true, -1) == 6 && basic.item.magazine == 0 && !basic.item.chamber
                        && basicPlayer.inventory.ammoInserted == 6 && basicPlayer.world.spawned.isEmpty(),
                "ordinary inventory receives the magazine and chamber exactly once");

        Fixture partial = new Fixture(new Player(), 5, true);
        check(partial.unload(false, 2) == 2 && partial.item.magazine == 3 && partial.item.chamber,
                "partial magazine unload does not touch the chamber");
        check(partial.unload(true, 0) == 1 && partial.item.magazine == 3 && !partial.item.chamber,
                "a chamber-only request leaves magazine rounds untouched");
        check(partial.unload(true, -2) == 0 && partial.item.magazine == 3,
                "invalid amounts cannot change the gun");

        Fixture openBolt = new Fixture(new Player(), 2, true);
        TimelessAPI.INDEX.data.bolt = Bolt.OPEN_BOLT;
        check(openBolt.unload(true, -1) == 2 && openBolt.item.magazine == 0 && openBolt.item.chamber,
                "a stray open-bolt chamber bit is not refunded");

        Fixture missing = new Fixture(new Player(), 4, true);
        TimelessAPI.ammoAvailable = false;
        check(missing.unload(true, -1) == 0 && missing.item.magazine == 4 && missing.item.chamber,
                "missing ammunition definitions do not create items or clear rounds");
        TimelessAPI.ammoAvailable = true;
        missing.shooter.world.client = true;
        check(missing.unload(true, -1) == 0 && missing.item.magazine == 4, "client calls never settle ammo");

        Player boxedPlayer = new Player();
        Fixture boxed = new Fixture(boxedPlayer, 12, true);
        Box boxItem = new Box();
        ItemStack oldBox = new ItemStack(boxItem);
        oldBox.ammoId = AMMO; oldBox.ammoCount = 40; oldBox.borrowed = true;
        boxedPlayer.inventory.setItem(0, oldBox);
        check(boxed.unload(true, -1) == 13 && boxedPlayer.inventory.getItem(0) != oldBox
                        && oldBox.ammoCount == 40 && boxedPlayer.inventory.getItem(0).ammoCount == 48
                        && boxedPlayer.inventory.changes == 1 && boxedPlayer.inventory.ammoInserted == 5,
                "finite boxes are filled by replacement first; leftover rounds go to inventory");

        Player blockedPlayer = new Player();
        Fixture blocked = new Fixture(blockedPlayer, 4, true);
        ItemStack creativeBox = new ItemStack(boxItem);
        creativeBox.ammoId = AMMO; creativeBox.creativeBox = true; creativeBox.borrowed = true;
        blockedPlayer.inventory.setItem(0, creativeBox);
        blockedPlayer.inventory.ammoCapacity = 0; blockedPlayer.world.acceptedLimit = 0;
        check(blocked.unload(true, -1) == 0 && blocked.item.magazine == 4 && blocked.item.chamber
                        && blockedPlayer.inventory.getItem(0) == creativeBox && creativeBox.ammoCount == 0,
                "creative boxes and rejected inventory/drop cannot accept or destroy rounds");

        Player partialPlayer = new Player();
        Fixture partialDrop = new Fixture(partialPlayer, 5, true);
        partialPlayer.inventory.ammoCapacity = 3; partialPlayer.world.acceptedLimit = 0;
        check(partialDrop.unload(true, -1) == 3 && partialPlayer.inventory.ammoInserted == 3
                        && partialDrop.item.magazine == 2 && partialDrop.item.chamber && partialPlayer.world.spawned.isEmpty(),
                "partial inventory insertion is settled even when the overflow entity is rejected");

        Player dropPlayer = new Player();
        Fixture drop = new Fixture(dropPlayer, 40, true);
        dropPlayer.inventory.ammoCapacity = 0; dropPlayer.world.acceptedLimit = 1;
        check(drop.unload(true, -1) == 16 && drop.item.magazine == 24 && drop.item.chamber
                        && dropPlayer.world.spawned.size() == 1 && dropPlayer.world.spawned.get(0).stack.getCount() == 16
                        && dropPlayer.world.spawned.get(0).delayed,
                "each successful entity is settled before a later rejected spawn");

        LivingEntity mob = new LivingEntity();
        Fixture mobDrop = new Fixture(mob, 4, true);
        check(mobDrop.unload(true, -1) == 5 && mobDrop.item.magazine == 0 && !mobDrop.item.chamber
                        && mob.world.spawned.size() == 1 && mob.world.spawned.get(0).stack.getCount() == 5,
                "unclaimed non-player refunds use a verified world drop");
        LivingEntity noDropMob = new LivingEntity();
        Fixture noDrop = new Fixture(noDropMob, 4, true);
        noDropMob.world.acceptedLimit = 0;
        check(noDrop.unload(true, -1) == 0 && noDrop.item.magazine == 4 && noDrop.item.chamber,
                "non-player retains rounds if the world refuses the drop");

        Fixture dummy = new Fixture(new Player(), 4, true);
        dummy.item.dummy = true; dummy.item.reserve = 3; dummy.item.limited = true; dummy.item.reserveLimit = 5;
        check(dummy.unload(true, -1) == 2 && dummy.item.reserve == 5 && dummy.item.magazine == 2 && dummy.item.chamber,
                "a capped dummy reserve partially accepts magazine rounds");
        dummy.item.reserveLimit = 7;
        check(dummy.unload(true, 0) == 1 && dummy.item.reserve == 6 && dummy.item.magazine == 2 && !dummy.item.chamber,
                "dummy chamber refund obeys the explicit amount");
        dummy.item.reserve = -1;
        check(dummy.unload(true, -1) == 0 && dummy.item.magazine == 2, "corrupt negative dummy reserve is rejected");
        check(dummy.item.findAndExtractDummyAmmo(dummy.gun, 2) == 0 && dummy.item.reserve == -1,
                "extracting from corrupt negative reserve cannot add virtual rounds");
        dummy.item.reserve = 3;
        check(dummy.item.findAndExtractDummyAmmo(dummy.gun, -2) == 0 && dummy.item.reserve == 3,
                "negative extraction cannot create virtual rounds");
        check(dummy.item.findAndExtractDummyAmmo(dummy.gun, 5) == 3 && dummy.item.reserve == 0,
                "positive extraction is capped by the available virtual reserve");

        Player creativePlayer = new Player(); creativePlayer.creative = true;
        Fixture creative = new Fixture(creativePlayer, 5, true);
        check(creative.unload(true, -1) == 6 && creative.item.magazine == 0 && !creative.item.chamber
                        && creativePlayer.inventory.ammoInserted == 0 && creativePlayer.world.spawned.isEmpty(),
                "creative unload clears virtual rounds without minting physical ammo");
        Fixture overflow = new Fixture(creativePlayer, Integer.MAX_VALUE, true);
        check(overflow.unload(true, -1) == Integer.MAX_VALUE && overflow.item.magazine == 0 && overflow.item.chamber
                        && overflow.unload(true, -1) == 1 && !overflow.item.chamber,
                "magazine plus chamber cannot overflow the returned integer count");

        Fixture capped = new Fixture(new Player(), 100_000, true);
        check(capped.unload(true, -1) == 4096 && capped.item.magazine == 95_904 && capped.item.chamber,
                "malformed loaded counts are bounded to 256 loose stacks per action");

        Fixture forbidden = new Fixture(new Player(), 5, true);
        // 26.3/sister discard rule (ported this round): infinite and fuel feeds settle by
        // debiting the gun without minting physical ammo — the returned settled count is
        // still reported, but nothing enters inventory or the world.
        Player forbiddenPlayer = (Player) forbidden.shooter;
        TimelessAPI.INDEX.data.reload.infinite = true;
        check(forbidden.unload(true, -1) == 6 && forbidden.item.magazine == 0 && !forbidden.item.chamber
                        && forbiddenPlayer.inventory.ammoInserted == 0 && forbiddenPlayer.world.spawned.isEmpty(),
                "infinite reload unload discards magazine and chamber without a physical refund");
        TimelessAPI.INDEX.data.reload.infinite = false;
        TimelessAPI.INDEX.data.reload.type = FeedType.FUEL;
        forbidden.item.magazine = 5;
        forbidden.item.chamber = true;
        check(forbidden.unload(true, -1) == 6 && forbidden.item.magazine == 0 && !forbidden.item.chamber
                        && forbiddenPlayer.inventory.ammoInserted == 0 && forbiddenPlayer.world.spawned.isEmpty(),
                "fuel reload unload discards magazine and chamber without a physical refund");
        TimelessAPI.INDEX.data.reload.type = FeedType.INVENTORY;
        forbidden.item.magazine = 5;
        forbidden.item.chamber = true;
        check(forbidden.unload(true, -1) == 0 && forbidden.item.magazine == 5 && forbidden.item.chamber,
                "direct-feed guns cannot be unloaded");

        Player customPlayer = new Player();
        Fixture custom = new Fixture(customPlayer, 3, true);
        Source source = new Source(); source.limit = 2; SOURCES.put(customPlayer, source);
        check(custom.unload(true, -1) == 2 && source.accepted == 2 && custom.item.magazine == 1 && custom.item.chamber
                        && customPlayer.inventory.ammoInserted == 0, "partial addon refund stays with its owner");
        source.limit = 0;
        check(custom.unload(true, -1) == 0 && custom.item.magazine == 1 && custom.item.chamber
                        && customPlayer.world.spawned.isEmpty(), "refused addon refunds never fall back to loose items");
        source.limit = 9; source.recurse = true;
        check(custom.unload(true, -1) == 2 && source.reentered == 0 && source.accepted == 4
                        && custom.item.magazine == 0 && !custom.item.chamber,
                "a reentrant addon cannot settle the same gun twice");

        LivingEntity customMob = new LivingEntity();
        Fixture mobSource = new Fixture(customMob, 1, true);
        Source throwing = new Source(); throwing.fail = true; SOURCES.put(customMob, throwing);
        try {
            mobSource.unload(true, -1);
            throw new AssertionError("expected source failure");
        } catch (IllegalStateException expected) {
            check(mobSource.item.magazine == 1 && mobSource.item.chamber, "failed uncommitted source leaves gun loaded");
        }
        throwing.fail = false;
        check(mobSource.unload(true, -1) == 2 && throwing.accepted == 2 && customMob.world.spawned.isEmpty(),
                "guard is removed after exceptions and non-player addons receive their refund");
        System.out.println("Production quick-unload settlement and ammo-box tests passed against game stubs");
    }
}
