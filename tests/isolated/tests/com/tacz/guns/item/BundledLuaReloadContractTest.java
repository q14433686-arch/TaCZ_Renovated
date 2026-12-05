package com.tacz.guns.item;

import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;
import org.luaj.vm2.LuaValue;

import static org.junit.jupiter.api.Assertions.*;

/** Actual bundled script names, primitive parameters and timings, with isolated game/API fixtures. */
class BundledLuaReloadContractTest {
    private static long milliseconds(LuaValue seconds) {
        return Math.round(seconds.checkdouble() * 1000);
    }

    private static ItemStack gun(ReloadFixture fixture, BundledReloadDataFixture.Gun data, int magazine) {
        var gun = fixture.gun(data.capacity(), magazine, FeedType.MAGAZINE, data.bolt());
        gun.index.data.reload.infinite = data.infinite();
        return gun;
    }

    @Test void m870DefaultsFeedChamberThenMagazineWithoutLosingRounds() throws Exception {
        try (var f = new ReloadFixture()) {
            var data = BundledReloadDataFixture.get("m870");
            assertEquals("m870_unload_gun_logic", data.script());
            assertEquals(5, data.capacity());
            assertEquals(Bolt.MANUAL_ACTION, data.bolt());
            assertFalse(data.infinite());
            f.source.amount = 6;
            var gun = gun(f, data, 0);
            var api = f.api(gun);
            api.params = data.params();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture(data.script(), api);
            assertTrue(lua.start());
            long feed = milliseconds(data.params().get("intro_empty_feed"));
            lua.tick(feed - 1);
            assertFalse(gun.barrel);
            assertEquals(6, f.total(gun));
            lua.tick(feed + 1);
            assertTrue(gun.barrel);
            assertEquals(0, gun.magazine);
            long completed = milliseconds(data.params().get("intro_empty"))
                    + milliseconds(data.params().get("loop_feed"))
                    + data.capacity() * milliseconds(data.params().get("loop")) + 1;
            lua.tick(completed);
            assertEquals(5, gun.magazine);
            assertEquals(0, f.source.amount);
            assertEquals(6, f.total(gun));
        }
    }

    @Test void taurusDefaultsUnloadBeforeRefillingPartialReserve() throws Exception {
        try (var f = new ReloadFixture()) {
            var data = BundledReloadDataFixture.get("taurus943");
            assertEquals("taurus943_gun_logic", data.script());
            assertEquals(8, data.capacity());
            assertEquals(Bolt.OPEN_BOLT, data.bolt());
            assertFalse(data.infinite());
            f.source.amount = 4;
            var gun = gun(f, data, 3);
            var api = f.api(gun);
            api.params = data.params();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture(data.script(), api);
            assertTrue(lua.start());
            long unload = milliseconds(data.params().get("unload_time"));
            lua.tick(unload - 1);
            assertEquals(3, gun.magazine);
            assertEquals(4, f.source.amount);
            lua.tick(unload + 1);
            assertEquals(0, gun.magazine);
            assertEquals(7, f.source.amount);
            long completed = milliseconds(data.params().get("intro"))
                    + milliseconds(data.params().get("loop_feed"))
                    + data.capacity() * milliseconds(data.params().get("loop")) + 1;
            lua.tick(completed);
            assertEquals(7, gun.magazine);
            assertEquals(0, f.source.amount);
            assertFalse(gun.barrel);
            assertEquals(7, f.total(gun));
        }
    }

    @Test void m4a1DefaultsFeedAtConfiguredTimeAndConservePartialReserve() throws Exception {
        try (var f = new ReloadFixture()) {
            var data = BundledReloadDataFixture.get("m4a1");
            assertEquals("xmag_reload_logic", data.script());
            assertEquals(30, data.capacity());
            assertEquals(Bolt.CLOSED_BOLT, data.bolt());
            assertFalse(data.infinite());
            f.source.amount = 9;
            var gun = gun(f, data, 0);
            var api = f.api(gun);
            api.params = data.params();
            api.reloadState = LuaReloadFixture.EMPTY_FEEDING;
            var lua = new LuaReloadFixture(data.script(), api);
            assertTrue(lua.start());
            long feed = milliseconds(data.params().get("empty_feed"));
            assertEquals(LuaReloadFixture.EMPTY_FEEDING, lua.tick(feed - 1).arg1().toint());
            assertEquals(9, f.source.amount);
            assertEquals(LuaReloadFixture.EMPTY_FINISHING, lua.tick(feed + 1).arg1().toint());
            assertTrue(gun.barrel);
            assertEquals(8, gun.magazine);
            assertEquals(0, f.source.amount);
            assertEquals(9, f.total(gun));
        }
    }
}
