package com.tacz.guns.item;

import com.tacz.guns.event.PlayerRespawnEvent;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Actual respawn event and extracted current reload method bodies, surrounded by fixtures. */
class ReloadContractTest {
    @Test void fuelReloadDoesNotDebitFullOrOverfullMagazine() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 10;
            var logic = new ModernKineticGunItem();
            var full = f.gun(10, 10, FeedType.FUEL, Bolt.OPEN_BOLT);
            logic.defaultReloadFinishing(f.api(full), true);
            var overfull = f.gun(10, 15, FeedType.FUEL, Bolt.OPEN_BOLT);
            var api = f.api(overfull);
            logic.defaultReloadFinishing(api, true);
            assertEquals(10, full.magazine);
            assertEquals(15, overfull.magazine);
            assertEquals(10, f.source.amount);
            assertEquals(1, api.putAmmoInMagazine(1));
            assertEquals(15, overfull.magazine);
        }
    }

    @Test void oneFuelItemFillsTheAvailableSpace() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 10;
            var gun = f.gun(10, 4, FeedType.FUEL, Bolt.OPEN_BOLT);
            new ModernKineticGunItem().defaultReloadFinishing(f.api(gun), true);
            assertEquals(10, gun.magazine);
            assertEquals(9, f.source.amount);
        }
    }

    @Test void normalReloadWithPartialReserveFeedsOneChamber() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 3;
            var gun = f.gun(10, 2, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            int before = f.total(gun);
            new ModernKineticGunItem().defaultReloadFinishing(f.api(gun), false);
            assertEquals(4, gun.magazine);
            assertTrue(gun.barrel);
            assertEquals(0, f.source.amount);
            assertEquals(before, f.total(gun));
        }
    }

    @Test void existingChamberRoundIsNotFedTwice() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 3;
            var gun = f.gun(10, 10, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            gun.barrel = true;
            new ModernKineticGunItem().defaultReloadFinishing(f.api(gun), false);
            assertEquals(10, gun.magazine);
            assertTrue(gun.barrel);
            assertEquals(3, f.source.amount);
        }
    }

    @Test void infiniteMagazineReloadDoesNotConsultReserve() {
        try (var f = new ReloadFixture()) {
            var gun = f.gun(10, 4, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            gun.index.data.reload.infinite = true;
            new ModernKineticGunItem().defaultReloadFinishing(f.api(gun), true);
            assertEquals(10, gun.magazine);
            assertEquals(0, f.source.amount);
        }
    }

    @Test void safeScriptHelpersOnlyLoadWhatWasActuallyFunded() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 2;
            var gun = f.gun(5, 2, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var api = f.api(gun);
            int before = f.total(gun);
            assertTrue(api.loadChamberFromReserve());
            assertEquals(1, api.loadMagazineFromReserve(3));
            assertEquals(0, api.loadMagazineFromReserve(1));
            assertFalse(api.loadChamberFromReserve());
            assertEquals(before, f.total(gun));
        }
    }

    @Test void sourceClaimingAmmoButSupplyingNoneCannotFundSafeHelpers() {
        try (var f = new ReloadFixture()) {
            f.source.forceHasAmmo = true;
            var gun = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var api = f.api(gun);
            assertTrue(api.hasAmmoToConsume());
            assertFalse(api.loadChamberFromReserve());
            assertEquals(0, api.loadMagazineFromReserve(5));
            assertFalse(gun.barrel);
            assertEquals(0, gun.magazine);
        }
    }

    @Test void respawnSkipsFullAndInventoryGunsButProcessesLaterStacks() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 5;
            var full = f.gun(10, 12, FeedType.FUEL, Bolt.OPEN_BOLT);
            var mag = f.gun(10, 8, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            var fuel = f.gun(8, 1, FeedType.FUEL, Bolt.OPEN_BOLT);
            var inventory = f.gun(10, 1, FeedType.INVENTORY, Bolt.OPEN_BOLT);
            f.player.getInventory().items.add(full);
            f.player.getInventory().items.add(new ItemStack(new Item(64)));
            f.player.getInventory().items.add(mag);
            f.player.getInventory().items.add(fuel);
            f.player.getInventory().items.add(inventory);
            PlayerRespawnEvent.onPlayerRespawn(new PlayerEvent.PlayerRespawnEvent(f.player));
            assertEquals(12, full.magazine);
            assertEquals(10, mag.magazine);
            assertEquals(8, fuel.magazine);
            assertEquals(1, inventory.magazine);
            assertEquals(2, f.source.amount);
        }
    }

    @Test void creativeRespawnFillsWithoutDebitingReserve() {
        try (var f = new ReloadFixture()) {
            f.player.creative = true;
            var gun = f.gun(4, 1, FeedType.FUEL, Bolt.OPEN_BOLT);
            f.player.getInventory().items.add(gun);
            PlayerRespawnEvent.onPlayerRespawn(new PlayerEvent.PlayerRespawnEvent(f.player));
            assertEquals(4, gun.magazine);
            assertEquals(0, f.source.amount);
        }
    }
}
