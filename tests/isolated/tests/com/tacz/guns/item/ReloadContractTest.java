package com.tacz.guns.item;

import com.tacz.guns.event.PlayerRespawnEvent;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.junit.jupiter.api.Test;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.OneArgFunction;
import org.luaj.vm2.lib.TwoArgFunction;
import org.luaj.vm2.lib.VarArgFunction;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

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

    @Test void fuelReloadUsesDummyOrInfiniteReservePolicies() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 3;
            var gun = f.gun(8, 2, FeedType.FUEL, Bolt.OPEN_BOLT);
            gun.useDummy = true; gun.dummy = 1;
            new ModernKineticGunItem().defaultReloadFinishing(f.api(gun), true);
            assertEquals(8, gun.magazine);
            assertEquals(0, gun.dummy);
            assertEquals(3, f.source.amount);
        }
        try (var f = new ReloadFixture()) {
            var gun = f.gun(8, 2, FeedType.FUEL, Bolt.OPEN_BOLT);
            gun.index.data.reload.infinite = true;
            new ModernKineticGunItem().defaultReloadFinishing(f.api(gun), true);
            assertEquals(8, gun.magazine);
            assertEquals(0, f.source.amount);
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

    @Test void animationAmmoQueryRecognizesInfiniteReloadWithoutReserve() {
        try (var f = new ReloadFixture()) {
            var gun = f.gun(8, 0, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            gun.index.data.reload.infinite = true;
            gun.useDummy = true; // a zero dummy reserve must not override infinite reload
            var context = new AnimationAmmoContextFixture(gun, f.player);
            assertTrue(context.hasAmmoToConsume(), "animation must not retreat while infinite reload can fill");
            assertTrue(new AnimationAmmoContextFixture(gun, null).hasAmmoToConsume());
            gun.index.data.reload.infinite = false;
            assertFalse(new AnimationAmmoContextFixture(gun, null).hasAmmoToConsume());
            assertEquals(0, gun.dummy); assertEquals(0, f.source.amount);
        }
    }

    @Test void animationAmmoQueryKeepsFiniteDummyAndCreativeRules() {
        try (var f = new ReloadFixture()) {
            var gun = f.gun(8, 0, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            var context = new AnimationAmmoContextFixture(gun, f.player);
            assertFalse(context.hasAmmoToConsume());
            f.source.amount = 2;
            assertTrue(context.hasAmmoToConsume());
            gun.useDummy = true;
            assertFalse(context.hasAmmoToConsume());
            gun.dummy = 1;
            assertTrue(context.hasAmmoToConsume());
            gun.dummy = 0; f.player.creative = true;
            assertTrue(context.hasAmmoToConsume());
        }
    }

    @Test void animationAmmoQueryHandlesUnboundOrMissingGunData() {
        try (var f = new ReloadFixture()) {
            f.player.creative = true;
            assertFalse(new AnimationAmmoContextFixture(null, f.player).hasAmmoToConsume());
            assertFalse(new AnimationAmmoContextFixture(new ItemStack(new Item(64)), f.player).hasAmmoToConsume());
            var gun = f.gun(8, 0, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            var context = new AnimationAmmoContextFixture(gun, f.player);
            gun.setCount(0);
            assertFalse(context.hasAmmoToConsume());

            f.player.creative = false;
            gun = f.gun(8, 0, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            gun.index.data.reload = null;
            context = new AnimationAmmoContextFixture(gun, f.player);
            assertFalse(context.hasAmmoToConsume());
            f.source.amount = 1;
            assertTrue(context.hasAmmoToConsume(), "missing reload data falls back to reserve query");
            gun.index = null;
            assertTrue(new AnimationAmmoContextFixture(gun, f.player).hasAmmoToConsume(),
                    "missing client gun data still uses the existing reserve query");
        }
    }

    @Test void bundledTaurusAnimationUsesInfiniteAmmoQuery() throws Exception {
        for (boolean infinite : new boolean[]{false, true}) {
            try (var f = new ReloadFixture()) {
                var gun = f.gun(8, 0, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
                gun.index.data.reload.infinite = infinite;
                var decision = new AnimationAmmoContextFixture(gun, f.player);
                var globals = LuaGlobalsFixture.create();
                var parent = globals.load("return {STATIC_TRACK_LINE=1, MAIN_TRACK=1, BOLT_CAUGHT_TRACK=2, "
                        + "main_track_states={idle={}}, bolt_caught_states={normal={}}}").call();
                globals.get("package").get("loaded").set("tacz_taurus500_state_machine", parent);
                var script = Path.of("src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/scripts/taurus943_state_machine.lua");
                LuaValue machine;
                try (var reader = Files.newBufferedReader(script)) { machine = globals.load(reader, "taurus_animation").call(); }
                var reload = machine.get("main_track_states").get("reload");
                reload.set("need_ammo", 8); reload.set("loaded_ammo", 0);
                var loops = new AtomicInteger(); var retreats = new AtomicInteger();
                var context = new LuaTable();
                context.set("hasAmmoToConsume", new OneArgFunction() {
                    @Override public LuaValue call(LuaValue self) { return LuaValue.valueOf(decision.hasAmmoToConsume()); }
                });
                context.set("trigger", new TwoArgFunction() {
                    @Override public LuaValue call(LuaValue self, LuaValue input) { retreats.incrementAndGet(); return NIL; }
                });
                context.set("getTrack", new VarArgFunction() {
                    @Override public Varargs invoke(Varargs args) { return LuaValue.valueOf("track"); }
                });
                context.set("isHolding", new TwoArgFunction() {
                    @Override public LuaValue call(LuaValue self, LuaValue track) { return TRUE; }
                });
                context.set("runAnimation", new VarArgFunction() {
                    @Override public Varargs invoke(Varargs args) {
                        assertEquals("reload_loop", args.arg(2).checkjstring()); loops.incrementAndGet(); return NIL;
                    }
                });
                reload.get("update").call(machine, context);
                assertEquals(infinite ? 1 : 0, loops.get());
                assertEquals(infinite ? 0 : 1, retreats.get());
                assertEquals(infinite ? 1 : 0, reload.get("loaded_ammo").toint());
            }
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

    @Test void defaultMagazineAndManualReloadRetainReentrantPaidOverflow() {
        for (var feed : new FeedType[]{FeedType.MAGAZINE, FeedType.MANUAL}) {
            try (var f = new ReloadFixture()) {
                f.source.amount = 5;
                var gun = f.gun(5, 0, feed, Bolt.OPEN_BOLT);
                f.source.onConsume = () -> gun.capacity = 2;
                int before = f.total(gun);
                new ModernKineticGunItem().defaultReloadFinishing(f.api(gun), true);
                assertEquals(5, gun.magazine, feed.toString());
                assertEquals(before, f.total(gun), feed.toString());
            }
        }
    }

    @Test void reentrantSourceShrinkingCapacityRetainsPaidOverflowOnGun() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 5;
            var gun = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            f.source.onConsume = () -> gun.capacity = 2;
            int before = f.total(gun);
            assertEquals(5, f.api(gun).loadMagazineFromReserve(5));
            assertEquals(5, gun.magazine); // temporarily over capacity, not discarded
            assertEquals(0, f.source.amount);
            assertEquals(before, f.total(gun));
        }
    }

    @Test void reentrantApiRebindingDoesNotCreditAnotherGun() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 3;
            var original = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var replacement = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var api = f.api(original);
            f.source.onConsume = () -> api.setItemStack(replacement);
            assertEquals(0, api.loadMagazineFromReserve(3), "rebound transfer must stop its script loop");
            assertEquals(3, original.magazine, "already-debited rounds stay with the original gun");
            assertEquals(0, replacement.magazine);
            assertEquals(0, f.source.amount);
        }
    }

    @Test void reentrantOwnerRebindingStopsTransferAndKeepsPaidRoundsOnOriginalGun() {
        try (var f = new ReloadFixture(); var other = new ReloadFixture()) {
            f.source.amount = 1;
            var gun = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var api = f.api(gun);
            f.source.onConsume = () -> api.setShooter(other.player);
            assertEquals(0, api.loadMagazineFromReserve(1));
            assertEquals(1, gun.magazine);
            assertEquals(0, f.source.amount);
            assertEquals(0, other.source.amount);
        }
    }

    @Test void defaultReloadDoesNotChamberAReboundGun() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 2;
            var original = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var replacement = f.gun(5, 2, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var api = f.api(original);
            f.source.onConsume = () -> api.setItemStack(replacement);
            new ModernKineticGunItem().defaultReloadFinishing(api, false);
            assertEquals(2, original.magazine);
            assertEquals(2, replacement.magazine);
            assertFalse(replacement.barrel);
        }
    }

    @Test void reentrantApiRebindingDoesNotChamberAnotherGun() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 1;
            var original = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var replacement = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var api = f.api(original);
            f.source.onConsume = () -> api.setItemStack(replacement);
            assertFalse(api.loadChamberFromReserve());
            assertEquals(1, original.magazine);
            assertFalse(original.barrel);
            assertFalse(replacement.barrel);
            assertEquals(0, replacement.magazine);
        }
    }

    @Test void reentrantSourceFillingChamberDoesNotDiscardTheDebitedRound() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 1;
            var gun = f.gun(1, 1, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            f.source.onConsume = () -> { gun.magazine = 0; gun.barrel = true; };
            int before = f.total(gun);
            assertFalse(f.api(gun).loadChamberFromReserve());
            assertTrue(gun.barrel);
            assertEquals(1, gun.magazine);
            assertEquals(before, f.total(gun));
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

    @Test void respawnRetainsPaidRoundsWhenProviderShrinksCapacity() {
        for (var feed : new FeedType[]{FeedType.MAGAZINE, FeedType.MANUAL}) {
            try (var f = new ReloadFixture()) {
                f.source.amount = 5;
                var gun = f.gun(5, 0, feed, Bolt.OPEN_BOLT);
                f.source.onConsume = () -> gun.capacity = 2;
                f.player.getInventory().items.add(gun);
                int before = f.total(gun);
                PlayerRespawnEvent.onPlayerRespawn(new PlayerEvent.PlayerRespawnEvent(f.player));
                assertEquals(5, gun.magazine, "paid rounds remain on the original gun: " + feed);
                assertEquals(before, f.total(gun));
            }
        }
    }

    @Test void respawnPreservesSisterInfiniteAmmoConsumptionPolicy() {
        for (var feed : new FeedType[]{FeedType.MAGAZINE, FeedType.FUEL}) {
            try (var f = new ReloadFixture()) {
                f.source.amount = 2;
                var gun = f.gun(5, 0, feed, Bolt.OPEN_BOLT);
                gun.index.data.reload.infinite = true;
                f.player.getInventory().items.add(gun);
                PlayerRespawnEvent.onPlayerRespawn(new PlayerEvent.PlayerRespawnEvent(f.player));
                // The sister's respawn hook consumes in survival even when reload.infinite is true.
                assertEquals(feed == FeedType.FUEL ? 5 : 2, gun.magazine, feed.toString());
                assertEquals(feed == FeedType.FUEL ? 1 : 0, f.source.amount, feed.toString());
            }
            try (var f = new ReloadFixture()) {
                var gun = f.gun(5, 0, feed, Bolt.OPEN_BOLT);
                gun.index.data.reload.infinite = true;
                f.player.getInventory().items.add(gun);
                PlayerRespawnEvent.onPlayerRespawn(new PlayerEvent.PlayerRespawnEvent(f.player));
                assertEquals(0, gun.magazine, "respawn differs from ordinary infinite reload: " + feed);
            }
        }
    }

    @Test void respawnUsesDummyReserveBeforeRegisteredSource() {
        try (var f = new ReloadFixture()) {
            f.source.amount = 7;
            var gun = f.gun(5, 0, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            gun.useDummy = true; gun.dummy = 3;
            f.player.getInventory().items.add(gun);
            PlayerRespawnEvent.onPlayerRespawn(new PlayerEvent.PlayerRespawnEvent(f.player));
            assertEquals(3, gun.magazine);
            assertEquals(0, gun.dummy);
            assertEquals(7, f.source.amount);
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
