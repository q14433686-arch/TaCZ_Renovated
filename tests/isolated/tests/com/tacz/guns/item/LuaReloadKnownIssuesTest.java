package com.tacz.guns.item;

import com.tacz.guns.resource.pojo.data.gun.FeedType;
import org.junit.jupiter.api.Test;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Desired invariants, intentionally run as expected failures, not passing regression tests.
 * The launcher requires these to fail by the stated assertion (not by an infrastructure error).
 * Remove/reclassify a probe when its underlying bug is fixed.
 */
class LuaReloadKnownIssuesTest {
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
            assertEquals(before, f.total(gun), "XFAIL: active M870 ignores magazine insertion overflow");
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
            assertEquals(before, f.total(gun), "XFAIL: Taurus ignores magazine insertion overflow");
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
            assertEquals(before, f.total(gun), "XFAIL: xmag removes a round even when the chamber is occupied");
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
            assertEquals(before, f.total(gun), "XFAIL: legacy M870 unconditionally fills its chamber");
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
            assertTrue(lua.start());
            try {
                lua.tick(100);
            } catch (LuaError error) {
                assertTrue(error.getMessage().contains("arithmetic") && error.getMessage().contains("nil"),
                        "Unexpected Lua error instead of the known missing-timing failure");
                fail("XFAIL: M870 multiplies nil before validating timing", error);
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
            assertEquals(8, gun.magazine, "XFAIL: Taurus asks the empty reserve despite infinite reload");
        }
    }
}
