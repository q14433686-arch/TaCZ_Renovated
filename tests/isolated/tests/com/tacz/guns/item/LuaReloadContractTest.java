package com.tacz.guns.item;

import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import org.junit.jupiter.api.Test;
import org.luaj.vm2.LuaValue;
import static org.junit.jupiter.api.Assertions.*;

/** Executes pack Lua using the bundled LuaJ and selected real reload method bodies. */
class LuaReloadContractTest {
    @Test void activeM870DoesNotInventAChamberRoundWhenSourceReturnsZero() throws Exception {
        try (var f = new ReloadFixture()) {
            f.source.forceHasAmmo = true;
            var gun = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var api = f.api(gun);
            api.params = LuaReloadFixture.shotgunParams();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture("m870_unload_gun_logic", api);
            assertTrue(lua.start());
            lua.tick(101);
            assertFalse(gun.barrel);
            assertEquals(0, gun.magazine);
            assertEquals(0, f.source.amount);
        }
    }

    @Test void activeM870StopsAfterPartialUnloadWithoutLosingRounds() throws Exception {
        try (var f = new ReloadFixture()) {
            f.source.maxReturn = 1;
            var gun = f.gun(5, 2, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            gun.barrel = true;
            var api = f.api(gun);
            api.params = LuaReloadFixture.shotgunParams();
            api.params.set("unload_time", LuaValue.valueOf(.05));
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture("m870_unload_gun_logic", api);
            int before = f.total(gun);
            assertTrue(lua.start());
            assertEquals(LuaReloadFixture.EMPTY_FINISHING, lua.tick(60).arg1().toint());
            assertEquals(before, f.total(gun));
            assertTrue(gun.barrel);
            assertEquals(1, gun.magazine);
            assertEquals(1, f.source.amount);
        }
    }

    @Test void taurusUnloadsThenRefillsOnlyAvailableRounds() throws Exception {
        try (var f = new ReloadFixture()) {
            f.source.amount = 4;
            var gun = f.gun(8, 3, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            var api = f.api(gun);
            api.params = LuaReloadFixture.taurusParams();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture("taurus943_gun_logic", api);
            int before = f.total(gun);
            assertTrue(lua.start());
            lua.tick(60);
            assertEquals(0, gun.magazine);
            assertEquals(7, f.source.amount);
            lua.tick(3000);
            assertEquals(7, gun.magazine);
            assertEquals(0, f.source.amount);
            assertEquals(before, f.total(gun));
        }
    }

    @Test void taurusPartialUnloadInterruptsInsteadOfFilling() throws Exception {
        try (var f = new ReloadFixture()) {
            f.source.maxReturn = 1;
            var gun = f.gun(8, 3, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            var api = f.api(gun);
            api.params = LuaReloadFixture.taurusParams();
            var lua = new LuaReloadFixture("taurus943_gun_logic", api);
            int before = f.total(gun);
            assertTrue(lua.start());
            assertEquals(LuaReloadFixture.EMPTY_FINISHING, lua.tick(60).arg1().toint());
            assertEquals(2, gun.magazine);
            assertEquals(1, f.source.amount);
            assertEquals(before, f.total(gun));
        }
    }

    @Test void taurusCreativeReloadDoesNotRequireReserve() throws Exception {
        try (var f = new ReloadFixture()) {
            f.player.creative = true;
            var gun = f.gun(8, 0, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            var api = f.api(gun);
            api.params = LuaReloadFixture.taurusParams();
            var lua = new LuaReloadFixture("taurus943_gun_logic", api);
            assertTrue(lua.start());
            lua.tick(3000);
            assertEquals(8, gun.magazine);
            assertEquals(0, f.source.amount);
        }
    }

    @Test void taurusRejectsInvalidTimingsAndInterruptedCacheIsSafe() throws Exception {
        try (var f = new ReloadFixture()) {
            var gun = f.gun(8, 0, FeedType.MAGAZINE, Bolt.OPEN_BOLT);
            var api = f.api(gun);
            api.params = LuaReloadFixture.taurusParams();
            api.params.set("loop", LuaValue.valueOf(0));
            var lua = new LuaReloadFixture("taurus943_gun_logic", api);
            assertFalse(lua.start());
            assertEquals(LuaReloadFixture.NOT_RELOADING, lua.tick(0).arg1().toint());
            assertDoesNotThrow(() -> lua.interrupt(0));
        }
    }

    @Test void xmagUsesOnlyPartialReserveAndMovesOneRoundToEmptyChamber() throws Exception {
        try (var f = new ReloadFixture()) {
            f.source.amount = 2;
            var gun = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var api = f.api(gun);
            api.params = LuaReloadFixture.xmagParams();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture("xmag_reload_logic", api);
            int before = f.total(gun);
            assertTrue(lua.start());
            assertEquals(LuaReloadFixture.EMPTY_FINISHING, lua.tick(150).arg1().toint());
            assertEquals(1, gun.magazine);
            assertTrue(gun.barrel);
            assertEquals(0, f.source.amount);
            assertEquals(before, f.total(gun));
        }
    }

    @Test void xmagRejectsIncompleteTimingConfiguration() throws Exception {
        try (var f = new ReloadFixture()) {
            var gun = f.gun(5, 0, FeedType.MAGAZINE, Bolt.CLOSED_BOLT);
            var api = f.api(gun);
            api.params = LuaReloadFixture.xmagParams();
            api.params.set("empty_xmag_2_feed", LuaValue.NIL);
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture("xmag_reload_logic", api);
            assertEquals(LuaReloadFixture.NOT_RELOADING, lua.tick(150).arg1().toint());
        }
    }
}
