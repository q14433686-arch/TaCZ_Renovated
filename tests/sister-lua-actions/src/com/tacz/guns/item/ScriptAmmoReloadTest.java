package com.tacz.guns.item;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.ReloadState.StateType;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;
import org.luaj.vm2.lib.jse.JsePlatform;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Real ScriptAPI and shipped LuaJ scripts, with game, gun and source doubles. */
public final class ScriptAmmoReloadTest {
    private static final Path PACK = Path.of("src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz");
    private record GunCase(String gun, String script) { }
    private static final List<String> SCRIPTED_RELOADS = List.of("m870_gun_logic", "spas_12_gun_logic",
            "m1014_gun_logic", "kar98_gun_logic", "hk_mk23_logic", "xmag_reload_logic");

    private static List<GunCase> defaultCases() throws Exception {
        try (var files = Files.list(PACK.resolve("data/guns"))) {
            var result = new java.util.ArrayList<GunCase>();
            for (Path path : files.filter(p -> p.toString().endsWith("_data.json")).sorted().toList()) {
                JsonObject data = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
                if (!data.has("script")) continue;
                String scriptId = data.get("script").getAsString();
                String script = scriptId.substring(scriptId.indexOf(':') + 1);
                boolean optedIn = data.has("allow_ammo_unload") && data.get("allow_ammo_unload").getAsBoolean();
                if (SCRIPTED_RELOADS.contains(script)) {
                    check(optedIn, path + " is a tested script and must opt into quick unload");
                    String filename = path.getFileName().toString();
                    result.add(new GunCase(filename.substring(0, filename.length() - "_data.json".length()), script));
                } else if (script.equals("db_short_gun_logic")) {
                    check(optedIn, "the shooting-only script uses the tested Java reload fallback");
                } else {
                    check(!optedIn, path + " opts in an untested script; add its conservation coverage first");
                }
            }
            check(result.size() >= 20, "all shipped scripted reload data must be exercised");
            return result;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Fixture {
        final ModernKineticGunItem gun = new ModernKineticGunItem(new AbstractGunItem.Properties());
        final ItemStack stack = new ItemStack(gun);
        final LivingEntity shooter = new LivingEntity();
        final ShooterDataHolder holder = new ShooterDataHolder();
        final CommonGunIndex index = new CommonGunIndex();
        final ModernKineticGunScriptAPI api = new ModernKineticGunScriptAPI();
        Fixture() {
            TimelessAPI.index = index;
            shooter.hand = stack;
            api.setItemStack(stack);
            api.setShooter(shooter);
            api.setDataHolder(holder);
            AmmoSourceRegistry.available = AmmoSourceRegistry.debited = AmmoSourceRegistry.calls = 0;
            AmmoSourceRegistry.limit = Integer.MAX_VALUE;
            AmmoSourceRegistry.advertised = true;
        }
    }

    private static void transferBoundaries() {
        Fixture f = new Fixture();
        f.index.data.max = 4;
        check(!f.api.loadChamberFromReserve() && !f.gun.chamber, "an advisory but empty source cannot fund the chamber");
        check(f.api.loadMagazineFromReserve(4) == 0 && f.gun.magazine == 0, "empty source cannot fund a magazine");
        int calls = AmmoSourceRegistry.calls;
        check(f.api.consumeAmmoFromPlayer(-1) == 0 && f.api.loadMagazineFromReserve(0) == 0
                && AmmoSourceRegistry.calls == calls, "nonpositive amounts do not query or debit a source");

        AmmoSourceRegistry.available = 9;
        AmmoSourceRegistry.limit = 2;
        check(f.api.loadMagazineFromReserve(100) == 2 && f.gun.magazine == 2
                && AmmoSourceRegistry.debited == 2, "partial source inserts only funded rounds");
        AmmoSourceRegistry.limit = Integer.MAX_VALUE;
        check(f.api.loadMagazineFromReserve(Integer.MAX_VALUE) == 2 && f.gun.magazine == 4
                && AmmoSourceRegistry.debited == 4, "debit is capped at remaining capacity");
        calls = AmmoSourceRegistry.calls;
        check(f.api.loadMagazineFromReserve(5) == 0 && AmmoSourceRegistry.calls == calls, "full magazine is inert");
        f.gun.magazine = 7;
        check(f.api.putAmmoInMagazine(1) == 1 && f.gun.magazine == 7
                && f.api.loadMagazineFromReserve(1) == 0, "over-capacity rounds survive refused refit refunds");
        f.gun.magazine = 1;
        check(f.api.putAmmoInMagazine(Integer.MAX_VALUE) == Integer.MAX_VALUE - 3 && f.gun.magazine == 4,
                "insertion cannot overflow signed arithmetic");
        f.gun.magazine = -1;
        check(f.api.putAmmoInMagazine(1) == 1 && f.api.loadMagazineFromReserve(1) == 0 && f.gun.magazine == -1,
                "invalid negative stored rounds are not silently repaired or funded");

        f.gun.magazine = 0;
        f.gun.inventory = true;
        calls = AmmoSourceRegistry.calls;
        check(!f.api.loadChamberFromReserve() && f.api.loadMagazineFromReserve(3) == 0
                && AmmoSourceRegistry.calls == calls, "inventory-direct feeding is not a magazine transfer");
        f.gun.inventory = false;
        f.index.data.bolt = Bolt.OPEN_BOLT;
        check(!f.api.loadChamberFromReserve(), "open bolt has no chamber to fund");
        f.index.data.bolt = Bolt.CLOSED_BOLT;
        f.gun.chamber = true;
        check(!f.api.loadChamberFromReserve() && AmmoSourceRegistry.calls == calls, "occupied chamber is inert");
        f.gun.chamber = false;
        f.shooter.needsAmmo = false;
        check(f.api.loadChamberFromReserve() && f.api.loadMagazineFromReserve(2) == 2
                && AmmoSourceRegistry.calls == calls, "creative reload bypasses source debit");
        f.shooter.needsAmmo = true;
        f.index.data.reload.infinite = true;
        check(f.api.hasAmmoToConsume() && f.api.loadMagazineFromReserve(2) == 2
                && AmmoSourceRegistry.calls == calls, "infinite reload bypasses source debit");
    }

    private static LuaValue toLua(JsonElement element) {
        if (element == null || element.isJsonNull()) return LuaValue.NIL;
        if (element.isJsonObject()) {
            LuaTable table = new LuaTable();
            element.getAsJsonObject().entrySet().forEach(e -> table.set(e.getKey(), toLua(e.getValue())));
            return table;
        }
        if (element.isJsonArray()) {
            LuaTable table = new LuaTable();
            for (int i = 0; i < element.getAsJsonArray().size(); i++) table.set(i + 1, toLua(element.getAsJsonArray().get(i)));
            return table;
        }
        var primitive = element.getAsJsonPrimitive();
        if (primitive.isBoolean()) return LuaValue.valueOf(primitive.getAsBoolean());
        if (primitive.isNumber()) return LuaValue.valueOf(primitive.getAsDouble());
        return LuaValue.valueOf(primitive.getAsString());
    }

    private static Globals globals() {
        Globals globals = JsePlatform.standardGlobals();
        for (StateType state : StateType.values()) globals.set(state.name(), state.ordinal());
        for (FireMode mode : FireMode.values()) globals.set(mode.name(), mode.ordinal());
        return globals;
    }

    private static LuaValue load(Globals globals, String script) throws Exception {
        return globals.load(Files.readString(PACK.resolve("scripts/" + script + ".lua")), script).call();
    }

    private static void reload(GunCase c, int budget, boolean tactical, boolean dummy, boolean creative, int limit,
                               boolean openBolt) throws Exception {
        reload(c, budget, tactical, dummy, creative, limit, openBolt, FireMode.SEMI, false);
    }

    private static void reload(GunCase c, int budget, boolean tactical, boolean dummy, boolean creative, int limit,
                               boolean openBolt, FireMode mode, boolean scoped) throws Exception {
        Fixture f = new Fixture();
        f.gun.mode = mode;
        f.gun.scoped = scoped;
        JsonObject data = JsonParser.parseString(Files.readString(PACK.resolve("data/guns/" + c.gun() + "_data.json"))).getAsJsonObject();
        f.index.param = toLua(data.get("script_param")).checktable();
        f.index.data.max = data.get("ammo_amount").getAsInt();
        f.index.data.bolt = openBolt ? Bolt.OPEN_BOLT : switch (data.get("bolt").getAsString()) {
            case "manual_action" -> Bolt.MANUAL_ACTION;
            case "open_bolt" -> Bolt.OPEN_BOLT;
            default -> Bolt.CLOSED_BOLT;
        };
        f.gun.magazine = tactical ? 1 : 0;
        f.gun.chamber = tactical && !openBolt;
        int initiallyLoaded = f.gun.magazine + (f.gun.chamber ? 1 : 0);
        f.gun.dummy = dummy;
        f.gun.reserve = dummy ? budget : 0;
        f.shooter.needsAmmo = !creative;
        AmmoSourceRegistry.available = dummy ? 0 : budget;
        AmmoSourceRegistry.limit = limit;
        f.holder.reloadStateType = tactical ? StateType.TACTICAL_RELOAD_FEEDING : StateType.EMPTY_RELOAD_FEEDING;
        f.index.script = load(globals(), c.script()).checktable();
        check(f.gun.startReload(f.holder, f.stack, f.shooter), c + " start_reload");
        for (int age : new int[]{0, 1000, 10000, 20000, 40000, 80000}) {
            if (!f.holder.reloadStateType.isReloading()) break;
            f.holder.reloadTimestamp = System.currentTimeMillis() - age;
            var state = f.gun.tickReload(f.holder, f.stack, f.shooter);
            f.holder.reloadStateType = state.getStateType();
        }
        String context = c + " budget=" + budget + " tactical=" + tactical + " dummy=" + dummy
                + " creative=" + creative + " per-call=" + limit + " open=" + openBolt
                + " mode=" + mode + " scoped=" + scoped;
        check(!f.holder.reloadStateType.isReloading(), "reload did not finish: " + context);
        int remaining = dummy ? f.gun.reserve : AmmoSourceRegistry.available;
        int loaded = f.gun.magazine + (f.gun.chamber ? 1 : 0);
        check(f.gun.magazine >= 0 && f.gun.magazine <= f.index.data.max, "magazine bounds: " + context);
        check(!openBolt || !f.gun.chamber, "open-bolt ammo was not put in chamber: " + context);
        if (creative) {
            check(remaining == budget && AmmoSourceRegistry.calls == 0, "creative must not debit: " + context);
        } else {
            check(remaining >= 0 && loaded + remaining == initiallyLoaded + budget,
                    "ammo not conserved: loaded=" + loaded + " reserve=" + remaining + " " + context);
            check(dummy ? AmmoSourceRegistry.calls == 0 : AmmoSourceRegistry.debited == budget - remaining,
                    "wrong reserve debited: " + context);
        }
    }

    private static void missingCache(GunCase c) throws Exception {
        if (c.script().equals("xmag_reload_logic")) return; // This script has no start_reload cache.
        Fixture f = new Fixture();
        JsonObject data = JsonParser.parseString(Files.readString(PACK.resolve("data/guns/" + c.gun() + "_data.json"))).getAsJsonObject();
        f.index.param = toLua(data.get("script_param")).checktable();
        f.holder.reloadStateType = StateType.EMPTY_RELOAD_FEEDING;
        f.index.script = load(globals(), c.script()).checktable();
        var result = f.gun.tickReload(f.holder, f.stack, f.shooter);
        check(result.getStateType() == StateType.NOT_RELOADING, c + " must end when the cache is absent");
        check(AmmoSourceRegistry.calls == 0 && !f.gun.chamber && f.gun.magazine == 0,
                c + " missing-cache tick must not transfer ammunition");
    }

    private static void luaUnloadArgumentBridge() {
        Fixture f = new Fixture();
        f.gun.unloadResult = 7;
        LuaValue call = globals().load("return function(api) return api:unloadAmmo(1, -1), api:unloadAmmo(2, 3), api:unloadAmmo(0, -2) end").call();
        Varargs result = call.invoke(CoerceJavaToLua.coerce(f.api));
        check(result.arg(1).checkint() == 7 && result.arg(2).checkint() == 0 && result.arg(3).checkint() == 0,
                "Lua receives actual result and invalid arguments are rejected");
        check(f.gun.unloadCalls == 1 && f.gun.lastUnloadChamber && f.gun.lastUnloadAmount == -1,
                "only valid Lua request reaches gun settlement");
    }

    private static void unloadDispatch() {
        Fixture f = new Fixture();
        f.index.script = globals().load("return {unload_ammo=function(api) api:unloadAmmo(0, 2) end}").call().checktable();
        f.gun.unloadAmmo(f.holder, f.stack, f.shooter);
        check(f.gun.unloadCalls == 1 && f.gun.fallbackCalls == 0
                && !f.gun.lastUnloadChamber && f.gun.lastUnloadAmount == 2,
                "actual item dispatches the Lua function through the production script API, with no fallback");
        f.index.script = new LuaTable();
        f.gun.unloadAmmo(f.holder, f.stack, f.shooter);
        check(f.gun.unloadCalls == 2 && f.gun.fallbackCalls == 1
                && f.gun.lastUnloadChamber && f.gun.lastUnloadAmount == -1, "absent function uses default settlement");
        f.index.script.set("unload_ammo", LuaValue.TRUE);
        try {
            f.gun.unloadAmmo(f.holder, f.stack, f.shooter);
            throw new AssertionError("non-function must not silently fall back");
        } catch (org.luaj.vm2.LuaError expected) {
            check(f.gun.unloadCalls == 2 && f.gun.fallbackCalls == 1, "invalid script value cannot settle twice");
        }
        f.index.script.set("unload_ammo", LuaValue.NIL);
        f.shooter.world.client = true;
        f.gun.unloadAmmo(f.holder, f.stack, f.shooter);
        f.shooter.world.client = false;
        f.gun.inventory = true;
        f.gun.unloadAmmo(f.holder, f.stack, f.shooter);
        f.gun.inventory = false;
        f.index.unloadAllowed = false;
        f.gun.unloadAmmo(f.holder, f.stack, f.shooter);
        TimelessAPI.index = null;
        f.gun.unloadAmmo(f.holder, f.stack, f.shooter);
        check(f.gun.unloadCalls == 2 && f.gun.fallbackCalls == 1,
                "client, inventory feed, denied capability and missing index cannot settle");
    }

    private static void defaultReloadFallback() throws Exception {
        for (int budget : new int[]{0, 2}) {
            Fixture f = new Fixture();
            f.index.script = load(globals(), "db_short_gun_logic").checktable(); // No scripted reload hooks.
            f.index.data.max = 4;
            f.index.data.bolt = Bolt.CLOSED_BOLT;
            AmmoSourceRegistry.available = budget;
            f.holder.reloadStateType = StateType.EMPTY_RELOAD_FEEDING;
            f.holder.reloadTimestamp = System.currentTimeMillis() - 10000;
            check(f.gun.startReload(f.holder, f.stack, f.shooter), "missing start_reload falls back to true");
            var result = f.gun.tickReload(f.holder, f.stack, f.shooter);
            check(result.getStateType() == StateType.NOT_RELOADING, "default reload crosses feed and finish");
            int loaded = f.gun.magazine + (f.gun.chamber ? 1 : 0);
            check(loaded + AmmoSourceRegistry.available == budget && loaded == AmmoSourceRegistry.debited,
                    "default Java fallback conserves rounds with a scripted shooting-only gun");
        }
        Fixture partial = new Fixture();
        partial.index.script = load(globals(), "db_short_gun_logic").checktable();
        partial.index.data.max = 4;
        AmmoSourceRegistry.available = 3;
        AmmoSourceRegistry.limit = 1;
        partial.holder.reloadStateType = StateType.EMPTY_RELOAD_FEEDING;
        partial.holder.reloadTimestamp = System.currentTimeMillis() - 10000;
        partial.gun.tickReload(partial.holder, partial.stack, partial.shooter);
        check(partial.gun.chamber && partial.gun.magazine == 0 && AmmoSourceRegistry.available == 2,
                "default reload puts only the partial source delivery into the chamber");

        Fixture overfull = new Fixture();
        overfull.index.data.max = 4;
        overfull.gun.magazine = 7;
        AmmoSourceRegistry.available = 3;
        overfull.holder.reloadStateType = StateType.TACTICAL_RELOAD_FEEDING;
        overfull.holder.reloadTimestamp = System.currentTimeMillis() - 10000;
        overfull.gun.tickReload(overfull.holder, overfull.stack, overfull.shooter);
        check(overfull.gun.magazine == 7 && AmmoSourceRegistry.available == 3 && AmmoSourceRegistry.calls == 0,
                "default reload cannot erase or debit over-capacity rounds");

        Fixture free = new Fixture();
        free.index.data.max = 4;
        free.index.data.bolt = Bolt.OPEN_BOLT;
        free.index.data.reload.infinite = true;
        free.holder.reloadStateType = StateType.EMPTY_RELOAD_FEEDING;
        free.holder.reloadTimestamp = System.currentTimeMillis() - 10000;
        free.gun.tickReload(free.holder, free.stack, free.shooter);
        check(free.gun.magazine == 4 && !free.gun.chamber && AmmoSourceRegistry.calls == 0,
                "infinite open-bolt default reload fills the magazine without debiting the source");
    }

    public static void main(String[] args) throws Exception {
        transferBoundaries();
        luaUnloadArgumentBridge();
        unloadDispatch();
        defaultReloadFallback();
        List<GunCase> cases = defaultCases();
        for (GunCase c : cases) {
            missingCache(c);
            for (boolean tactical : new boolean[]{false, true}) {
                for (int budget : new int[]{0, 2, 20}) {
                    reload(c, budget, tactical, false, false, Integer.MAX_VALUE, false);
                    reload(c, budget, tactical, true, false, Integer.MAX_VALUE, false);
                }
                reload(c, 2, tactical, false, false, 1, false);
                reload(c, 0, tactical, false, true, Integer.MAX_VALUE, false);
            }
        }
        reload(new GunCase("ak47", "xmag_reload_logic"), 2, false, false, false, Integer.MAX_VALUE, true);
        for (int budget : new int[]{0, 2}) {
            reload(new GunCase("spas_12", "spas_12_gun_logic"), budget, false, false, false, 1, false, FireMode.BURST, false);
            reload(new GunCase("hk_mk23", "hk_mk23_logic"), budget, false, false, false, 1, false, FireMode.BURST, false);
            reload(new GunCase("kar98", "kar98_gun_logic"), budget, false, false, false, 1, false, FireMode.SEMI, true);
        }
        System.out.println("Production ScriptAPI + LuaJ: " + cases.size()
                + " default gun data entries conserved supplied rounds against game/source doubles");
    }
}
