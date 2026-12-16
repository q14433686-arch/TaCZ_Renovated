package com.tacz.guns.item;

import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.luaj.vm2.LuaValue;
import static org.junit.jupiter.api.Assertions.*;

/** Former XFAIL scenarios, now regression tests against actual Lua and extracted API methods.
 * All players, guns, sources and clocks here are fixtures; no game integration is implied. */
class LuaReloadSafetyTest {
    private static long milliseconds(LuaValue seconds) { return Math.round(seconds.checkdouble() * 1000); }

    @Test void activeM870CapacityShrinkMustNotDestroyPaidRounds() throws Exception {
        try (var f = new ReloadFixture()) {
            var data = BundledReloadDataFixture.get("m870");
            f.source.amount = 10;
            var gun = f.gun(8, 0, FeedType.MAGAZINE, data.bolt());
            var api = f.api(gun);
            api.params = data.params();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture(data.script(), api);
            assertTrue(lua.start());
            lua.tick(milliseconds(data.params().get("intro_empty_feed")) + 1);
            int before = f.total(gun);
            assertEquals(10, before);
            assertTrue(gun.barrel);
            gun.capacity = 5; // simulate removing an extended magazine during a reload
            long completed = milliseconds(data.params().get("intro_empty"))
                    + milliseconds(data.params().get("loop_feed"))
                    + 8 * milliseconds(data.params().get("loop")) + 1;
            lua.tick(completed);
            assertEquals(before, f.total(gun), "paid M870 rounds must be retained");
        }
    }

    @Test void taurusCapacityShrinkMustNotDestroyPaidRounds() throws Exception {
        try (var f = new ReloadFixture()) {
            var data = BundledReloadDataFixture.get("taurus943");
            f.source.amount = 10;
            var gun = f.gun(8, 0, FeedType.MAGAZINE, data.bolt());
            var api = f.api(gun);
            api.params = data.params();
            var lua = new LuaReloadFixture(data.script(), api);
            assertTrue(lua.start());
            lua.tick(milliseconds(data.params().get("unload_time")) + 1);
            int before = f.total(gun);
            assertEquals(10, before);
            assertEquals(8, api.cached.get("needed_count").toint());
            gun.capacity = 5;
            long completed = milliseconds(data.params().get("intro"))
                    + milliseconds(data.params().get("loop_feed"))
                    + 8 * milliseconds(data.params().get("loop")) + 1;
            lua.tick(completed);
            assertEquals(before, f.total(gun), "paid Taurus rounds must be retained");
        }
    }

    @Test void xmagMustNotFeedAnAlreadyOccupiedChamber() throws Exception {
        try (var f = new ReloadFixture()) {
            var data = BundledReloadDataFixture.get("m4a1");
            f.source.amount = 1;
            var gun = f.gun(5, 0, FeedType.MAGAZINE, data.bolt());
            gun.barrel = true;
            var api = f.api(gun);
            api.params = data.params();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture(data.script(), api);
            int before = f.total(gun);
            assertEquals(2, before);
            assertEquals(LuaReloadFixture.EMPTY_FINISHING,
                    lua.tick(milliseconds(data.params().get("empty_feed")) + 1).arg1().toint());
            assertEquals(before, f.total(gun), "occupied chamber must not receive a second round");
        }
    }

    @Test void legacyM870MustNotLoadAnUnfundedChamber() throws Exception {
        try (var f = new ReloadFixture()) {
            var data = BundledReloadDataFixture.get("m870");
            f.source.forceHasAmmo = true;
            var gun = f.gun(5, 0, FeedType.MAGAZINE, data.bolt());
            var api = f.api(gun);
            api.params = data.params();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture("m870_gun_logic", api); // explicitly exercise the legacy script
            assertTrue(lua.start());
            assertTrue(api.hasAmmoToConsume());
            int before = f.total(gun);
            assertEquals(0, before);
            lua.tick(milliseconds(data.params().get("intro_empty_feed")) + 1);
            assertEquals(before, f.total(gun), "a zero debit must not create a chambered round");
        }
    }

    @Test void activeM870MissingTimingShouldNotThrow() throws Exception {
        try (var f = new ReloadFixture()) {
            var data = BundledReloadDataFixture.get("m870");
            var gun = f.gun(data.capacity(), 0, FeedType.MAGAZINE, data.bolt());
            var api = f.api(gun);
            api.params = data.params();
            api.params.set("intro_empty", LuaValue.NIL); // deliberately corrupt one default timing
            var lua = new LuaReloadFixture(data.script(), api);
            assertFalse(lua.start(), "invalid timing must not start a reload");
            assertEquals(LuaReloadFixture.NOT_RELOADING,
                    assertDoesNotThrow(() -> lua.tick(100)).arg1().toint());
        }
    }

    @Test void bundledM1897ReloadUsesTheSharedScriptAndConservesRounds() throws Exception {
        try (var f = new ReloadFixture()) {
            var data = BundledReloadDataFixture.get("m1897");
            assertEquals("m870_unload_gun_logic", data.script());
            f.source.amount = data.capacity() + 1;
            var gun = f.gun(data.capacity(), 0, FeedType.MAGAZINE, data.bolt());
            var api = f.api(gun); api.params = data.params(); api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture(data.script(), api);
            int before = f.total(gun);
            assertTrue(lua.start());
            long completed = milliseconds(data.params().get("intro_empty"))
                    + milliseconds(data.params().get("loop_feed"))
                    + data.capacity() * milliseconds(data.params().get("loop")) + 1;
            lua.tick(completed);
            assertTrue(gun.barrel);
            assertEquals(data.capacity(), gun.magazine);
            assertEquals(before, f.total(gun));
        }
    }

    @Test void bothM870ScriptsRejectInvalidTimingsBeforeAnyAmmoIsTouched() throws Exception {
        for (String script : new String[]{"m870_unload_gun_logic", "m870_gun_logic"}) {
            for (String field : new String[]{"intro_empty", "intro", "loop", "ending", "intro_empty_feed", "loop_feed"}) {
                for (LuaValue invalid : new LuaValue[]{LuaValue.NIL, LuaValue.valueOf(-1),
                        LuaValue.valueOf(Double.POSITIVE_INFINITY), LuaValue.valueOf("bad")}) {
                    try (var f = new ReloadFixture()) {
                        f.source.amount = 5;
                        var gun = f.gun(5, 0, FeedType.MAGAZINE, Bolt.MANUAL_ACTION);
                        var api = f.api(gun); api.params = LuaReloadFixture.shotgunParams(); api.params.set(field, invalid);
                        var lua = new LuaReloadFixture(script, api);
                        assertFalse(lua.start(), script + " " + field);
                        assertEquals(LuaReloadFixture.NOT_RELOADING,
                                assertDoesNotThrow(() -> lua.tick(1000)).arg1().toint());
                        assertEquals(5, f.total(gun));
                    }
                }
            }
        }
    }

    @Test void bothM870ScriptsRejectZeroLoopAndMalformedBoltTimings() throws Exception {
        for (String script : new String[]{"m870_unload_gun_logic", "m870_gun_logic"}) {
            try (var f = new ReloadFixture()) {
                var gun = f.gun(5, 0, FeedType.MAGAZINE, Bolt.MANUAL_ACTION);
                var api = f.api(gun); api.params = LuaReloadFixture.shotgunParams(); api.params.set("loop", 0);
                var lua = new LuaReloadFixture(script, api);
                assertFalse(lua.start());
                assertFalse(assertDoesNotThrow(() -> lua.script.get("tick_bolt").call(lua.luaApi)).toboolean());
            }
        }
    }

    @Test void emptyXmagFeedsExactlyOnceAcrossSubsequentTicks() throws Exception {
        try (var f = new ReloadFixture()) {
            f.source.amount = 10;
            var gun = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var api = f.api(gun); api.params = LuaReloadFixture.xmagParams(); api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture("xmag_reload_logic", api);
            int before = f.total(gun);
            assertTrue(lua.start());
            api.reloadState = lua.tick(150).arg1().toint();
            assertEquals(LuaReloadFixture.EMPTY_FINISHING, api.reloadState);
            int remaining = f.source.amount, magazine = gun.magazine;
            lua.tick(160); lua.tick(700);
            assertEquals(remaining, f.source.amount); assertEquals(magazine, gun.magazine);
            assertTrue(gun.barrel); assertEquals(before, f.total(gun));
        }
    }

    @Test void xmagPreservesExistingFeedAndOpenBoltBehavior() throws Exception {
        try (var f = new ReloadFixture()) {
            var gun = f.gun(5, 2, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var api = f.api(gun); api.params = LuaReloadFixture.xmagParams();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture("xmag_reload_logic", api);
            assertTrue(lua.start()); lua.tick(150);
            assertTrue(gun.barrel, "a round already in the magazine can still be fed");
            assertEquals(1, gun.magazine);
            assertEquals(0, f.source.amount);
        }
        try (var f = new ReloadFixture()) {
            f.source.amount = 2;
            var gun = f.gun(5, 0, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            var api = f.api(gun); api.params = LuaReloadFixture.xmagParams();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture("xmag_reload_logic", api);
            assertTrue(lua.start()); lua.tick(150);
            assertFalse(gun.barrel, "open bolt does not have a separately chambered round");
            assertEquals(2, gun.magazine);
            assertEquals(0, f.source.amount);
        }
    }

    @Test void xmagUsesDummyAndInfiniteReservePolicies() throws Exception {
        try (var f = new ReloadFixture()) {
            f.source.amount = 7;
            var gun = f.gun(4, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            gun.useDummy = true; gun.dummy = 2;
            var api = f.api(gun); api.params = LuaReloadFixture.xmagParams();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture("xmag_reload_logic", api);
            assertTrue(lua.start()); lua.tick(150);
            assertTrue(gun.barrel); assertEquals(1, gun.magazine);
            assertEquals(0, gun.dummy); assertEquals(7, f.source.amount);
        }
        try (var f = new ReloadFixture()) {
            f.source.amount = 7;
            var gun = f.gun(4, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            gun.index.data.reload.infinite = true;
            var api = f.api(gun); api.params = LuaReloadFixture.xmagParams();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture("xmag_reload_logic", api);
            assertTrue(lua.start()); lua.tick(150);
            assertTrue(gun.barrel); assertEquals(3, gun.magazine);
            assertEquals(7, f.source.amount);
        }
    }

    @Test void xmagDoesNotChamberAfterSourceRebindsStackOrShooter() throws Exception {
        for (boolean replaceStack : new boolean[]{true, false}) {
            try (var f = new ReloadFixture(); var other = new ReloadFixture()) {
                f.source.amount = 2;
                var original = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
                var replacement = f.gun(5, 2, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
                var api = f.api(original);
                api.params = LuaReloadFixture.xmagParams();
                api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
                f.source.onConsume = replaceStack ? () -> api.setItemStack(replacement) : () -> api.setShooter(other.player);
                var lua = new LuaReloadFixture("xmag_reload_logic", api);
                assertTrue(lua.start());
                lua.tick(150);
                assertEquals(2, original.magazine, "paid rounds remain on the original gun");
                assertFalse(original.barrel, "old script must not chamber after a rebind");
                assertEquals(2, replacement.magazine, "old script must not remove from a different gun");
                assertFalse(replacement.barrel, "old script must not chamber a different gun");
                assertEquals(0, f.source.amount);
            }
        }
    }

    @Test void deterministicCapacityChangesConserveRoundsAcrossAllThreeLoopScripts() throws Exception {
        var random = new Random(0x26_03_120L);
        for (String script : new String[]{"m870_unload_gun_logic", "m870_gun_logic", "taurus943_gun_logic"}) {
            boolean revolver = script.startsWith("taurus");
            for (int i = 0; i < 80; i++) {
                try (var f = new ReloadFixture()) {
                    int initialCapacity = 1 + random.nextInt(10);
                    f.source.amount = random.nextInt(16);
                    var gun = f.gun(initialCapacity, 0, FeedType.MAGAZINE, revolver ? Bolt.OPEN_BOLT : Bolt.MANUAL_ACTION);
                    var api = f.api(gun); api.params = revolver ? LuaReloadFixture.taurusParams() : LuaReloadFixture.shotgunParams();
                    api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
                    var lua = new LuaReloadFixture(script, api);
                    int before = f.total(gun);
                    assertTrue(lua.start());
                    lua.tick(revolver ? 60 : 101);
                    gun.capacity = random.nextInt(initialCapacity + 1);
                    lua.tick(10_000); lua.tick(10_500);
                    assertEquals(before, f.total(gun), script + " trial " + i);
                    assertTrue(gun.magazine >= 0);
                }
            }
        }
    }

    @Test void taurusInfiniteReloadShouldNotNeedAReserve() throws Exception {
        try (var f = new ReloadFixture()) {
            var data = BundledReloadDataFixture.get("taurus943");
            var gun = f.gun(data.capacity(), 0, FeedType.MAGAZINE, data.bolt());
            gun.index.data.reload.infinite = true; // deliberately override the default configuration
            var api = f.api(gun);
            api.params = data.params();
            var lua = new LuaReloadFixture(data.script(), api);
            assertTrue(lua.start());
            assertTrue(api.hasAmmoToConsume());
            assertEquals(0, f.source.amount);
            long completed = milliseconds(data.params().get("intro"))
                    + milliseconds(data.params().get("loop_feed"))
                    + data.capacity() * milliseconds(data.params().get("loop")) + 1;
            lua.tick(completed);
            assertEquals(8, gun.magazine, "infinite reload must not require a reserve");
        }
    }
}
