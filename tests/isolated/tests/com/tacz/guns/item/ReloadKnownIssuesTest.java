package com.tacz.guns.item;

import com.tacz.guns.event.PlayerRespawnEvent;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Deliberate reentrant provider counterexamples, not ordinary game scenarios or passing tests. */
class ReloadKnownIssuesTest {
    @Test void reentrantSourceFillsIntCounterAndRejectsRefund() {
        try (var f = new ReloadFixture()) {
            // The source independently moves a second round into the magazine while the first
            // debit is still on the call stack. No further int-backed round can fit on the gun.
            f.source.amount = 2;
            f.source.maxReturn = 0;
            var gun = f.gun(Integer.MAX_VALUE, Integer.MAX_VALUE - 1, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            long before = (long) gun.magazine + f.source.amount;
            f.source.onConsume = () -> { f.source.amount--; gun.magazine++; };
            f.api(gun).loadMagazineFromReserve(1);
            assertEquals(before, (long) gun.magazine + f.source.amount,
                    "XFAIL: saturated int magazine cannot hold a reentrant debit and provider rejects refunds");
        }
    }

    @Test void reentrantFuelSourceRemovesAllCapacityDuringDebit() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 1;
            f.source.maxReturn = 0;
            var gun = f.gun(8, 0, FeedType.FUEL, Bolt.OPEN_BOLT);
            f.source.onConsume = () -> gun.capacity = 0;
            new ModernKineticGunItem().defaultReloadFinishing(f.api(gun), true);
            assertEquals(0, gun.magazine);
            assertEquals(1, f.source.amount,
                    "XFAIL: fuel item is spent when a provider removes all capacity during debit");
        }
    }

    @Test void reentrantFuelSourceRemovesAllCapacityDuringRespawnDebit() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 1;
            f.source.maxReturn = 0;
            var gun = f.gun(8, 0, FeedType.FUEL, Bolt.OPEN_BOLT);
            f.source.onConsume = () -> gun.capacity = 0;
            f.player.getInventory().items.add(gun);
            PlayerRespawnEvent.onPlayerRespawn(new PlayerEvent.PlayerRespawnEvent(f.player));
            assertEquals(0, gun.magazine);
            assertEquals(1, f.source.amount,
                    "XFAIL: respawn fuel item is spent when a provider removes all capacity during debit");
        }
    }

    @Test void reentrantDirectInventoryReloadLosesPaidOverflow() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 5;
            var gun = f.gun(5, 0, FeedType.INVENTORY, Bolt.OPEN_BOLT);
            gun.useInventory = true; // match real useInventoryAmmo, not the fixture's default
            f.source.onConsume = () -> gun.capacity = 2;
            int before = f.total(gun);
            // Bypass canReload/client/server entry guards deliberately; this is not a normal reload.
            new ModernKineticGunItem().defaultReloadFinishing(f.api(gun), true);
            assertEquals(before, f.total(gun),
                    "XFAIL: a direct inventory reload can discard a provider's paid overflow");
        }
    }

    @Test void reentrantSourceDestroysGunAndRejectsRefund() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 1;
            f.source.maxReturn = 0;
            var gun = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            f.source.onConsume = () -> gun.setCount(0);
            f.api(gun).loadMagazineFromReserve(1);
            assertTrue(gun.isEmpty());
            long accessible = f.source.amount + (gun.isEmpty() ? 0L : gun.magazine + (gun.barrel ? 1L : 0L));
            assertEquals(1, accessible,
                    "XFAIL: a provider can destroy the target stack during debit and refuse refunds");
        }
    }
}
