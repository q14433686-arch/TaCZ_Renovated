package com.tacz.guns.item;

import com.google.gson.Gson;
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
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import com.tacz.guns.resource.pojo.data.gun.GunHeatData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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
    /**
     * 有「换弹守恒」覆盖的脚本白名单。1.2 默认包新增的两把枪
     * （m1866 的 {@code m1866_gun_logic}、m870/m1897 的 {@code m870_unload_gun_logic}）
     * 都自带 start_reload 缓存 + tick_reload，形状与被测族一致，按门禁要求先补覆盖再放行 ——
     * 下面的 reload() 会跑全套 budget/tactical/creative 组合并逐项断言守恒。
     */
    private static final List<String> SCRIPTED_RELOADS = List.of("m870_gun_logic", "spas_12_gun_logic",
            "m1014_gun_logic", "kar98_gun_logic", "hk_mk23_logic", "xmag_reload_logic",
            "m1866_gun_logic", "m870_unload_gun_logic");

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
            AmmoSourceRegistry.consumeHook = null;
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
        // 26.3/sister saturation semantics replace the earlier 26.2 refusal: a corrupt
        // negative count is clamped to empty, so insertion funds from empty instead of
        // preserving the corrupt value or silently discarding the offered round.
        check(f.api.putAmmoInMagazine(1) == 0 && f.gun.magazine == 1,
                "negative stored rounds clamp to empty before insertion");
        check(f.api.loadMagazineFromReserve(1) == 1 && f.gun.magazine == 2,
                "clamped-empty magazine can be funded from reserve");
        f.gun.magazine = -1;
        // Deliberate deviation from the sister shape (proven by the m870/kar98 bolt
        // conservation case in CI): returning the negative count would let bolt scripts
        // that test ~= 0 chamber a round that does not exist.
        check(f.api.removeAmmoFromMagazine(1) == 0 && f.gun.magazine == -1,
                "corrupt negative stored rounds cannot become a successful Lua chamber feed");
        f.gun.magazine = 3;
        check(f.api.removeAmmoFromMagazine(-1) == 0 && f.api.removeAmmoFromMagazine(0) == 0
                && f.gun.magazine == 3, "nonpositive removal does not mutate the magazine");
        check(f.api.removeAmmoFromMagazine(Integer.MAX_VALUE) == 3 && f.gun.magazine == 0,
                "removal is bounded by stored rounds without overflow");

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

    /** 26.3 移植：自定义弹药源在扣款回调里把脚本 API 重绑到另一把枪时，已付弹药必须留在原枪上，
     * 返回值必须为 0（脚本循环停下），既不能记到新枪、也不能凭空消失。 */
    private static void rebindRetainsPaidRounds() {
        Fixture f = new Fixture();
        f.index.data.max = 10;
        f.gun.magazine = 0;
        AmmoSourceRegistry.available = 10;
        AmmoSourceRegistry.limit = Integer.MAX_VALUE;
        AbstractGunItem replacement = new AbstractGunItem();
        AmmoSourceRegistry.consumeHook = () -> f.api.setItemStack(new ItemStack(replacement));
        int retained = f.api.loadMagazineFromReserve(3);
        check(retained == 0, "rebind during debit stops the script loop instead of crediting another gun");
        check(AmmoSourceRegistry.debited == 3, "the provider debit still happened exactly once");
        check(f.gun.magazine == 3 && replacement.magazine == 0,
                "paid rounds are retained on the original gun, not discarded or credited to the replacement");
        AmmoSourceRegistry.consumeHook = null;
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

    private static void defaultFuelCapacity() {
        for (int[] counts : new int[][]{{0, 0}, {4, 4}, {4, 7}}) {
            Fixture f = new Fixture();
            f.index.data.reload.type = FeedType.FUEL;
            f.index.data.bolt = Bolt.OPEN_BOLT;
            f.index.data.max = counts[0];
            f.gun.magazine = counts[1];
            AmmoSourceRegistry.available = 1;
            f.gun.defaultReloadFinishing(f.api, true);
            check(AmmoSourceRegistry.calls == 0 && AmmoSourceRegistry.available == 1
                            && f.gun.magazine == counts[1],
                    "fuel reload with no remaining capacity must not consume a fuel item");
        }
        Fixture funded = new Fixture();
        funded.index.data.reload.type = FeedType.FUEL;
        funded.index.data.bolt = Bolt.OPEN_BOLT;
        funded.index.data.max = 4;
        AmmoSourceRegistry.available = 1;
        funded.gun.defaultReloadFinishing(funded.api, true);
        check(AmmoSourceRegistry.debited == 1 && funded.gun.magazine == 4,
                "one fuel item fills one nonempty magazine");
        Fixture empty = new Fixture();
        empty.index.data.reload.type = FeedType.FUEL;
        empty.index.data.bolt = Bolt.OPEN_BOLT;
        empty.index.data.max = 4;
        empty.gun.defaultReloadFinishing(empty.api, true);
        check(AmmoSourceRegistry.calls == 1 && empty.gun.magazine == 0,
                "an unavailable fuel item cannot grant ammunition");
        for (boolean creative : new boolean[]{true, false}) {
            Fixture free = new Fixture();
            free.index.data.reload.type = FeedType.FUEL;
            free.index.data.bolt = Bolt.OPEN_BOLT;
            free.index.data.max = 4;
            free.shooter.needsAmmo = !creative;
            free.index.data.reload.infinite = !creative;
            free.gun.defaultReloadFinishing(free.api, true);
            check(free.gun.magazine == 4 && AmmoSourceRegistry.calls == 0,
                    "creative or infinite fuel reload does not debit a source");
        }
    }

    private static void defaultReloadRejectsReboundTarget() {
        for (FeedType type : new FeedType[]{FeedType.FUEL, FeedType.MAGAZINE, FeedType.INVENTORY}) {
            Fixture f = new Fixture();
            f.index.data.reload.type = type;
            f.index.data.bolt = Bolt.CLOSED_BOLT;
            f.index.data.max = 4;
            AbstractGunItem replacement = new AbstractGunItem();
            replacement.magazine = 2;
            AmmoSourceRegistry.available = 1;
            AmmoSourceRegistry.consumeHook = () -> f.api.setItemStack(new ItemStack(replacement));
            f.gun.defaultReloadFinishing(f.api, false);
            check(replacement.magazine == 2 && !replacement.chamber,
                    "rebound " + type + " reload cannot insert into or chamber a replacement gun");
            check(AmmoSourceRegistry.debited == 1, "callback debited the source exactly once");
            if (type == FeedType.MAGAZINE) {
                check(f.gun.magazine == 1, "magazine reload retains the paid round on the original gun");
            }
            // FUEL and INVENTORY have no transactional refund interface. This fixture checks
            // the replacement is protected, not that a hostile source can always be refunded.
        }
        Fixture redrawn = new Fixture();
        redrawn.index.data.reload.type = FeedType.MAGAZINE;
        redrawn.index.data.bolt = Bolt.CLOSED_BOLT;
        redrawn.index.data.max = 4;
        AmmoSourceRegistry.available = 1;
        AmmoSourceRegistry.consumeHook = () -> redrawn.holder.generation++;
        redrawn.gun.defaultReloadFinishing(redrawn.api, false);
        check(redrawn.gun.magazine == 1 && !redrawn.gun.chamber,
                "same-stack redraw preserves paid rounds without chambering during the replacement action");
        AmmoSourceRegistry.consumeHook = null;
    }

    private static void staleEmptyReloadDoesNotDiscardChamber() throws Exception {
        for (boolean scripted : new boolean[]{false, true}) {
            Fixture f = new Fixture();
            f.index.data.max = 4;
            f.index.data.bolt = Bolt.CLOSED_BOLT;
            f.gun.magazine = 1;
            f.gun.chamber = true;
            if (scripted) {
                var data = JsonParser.parseString(Files.readString(PACK.resolve("data/guns/ak47_data.json"))).getAsJsonObject();
                f.index.param = toLua(data.get("script_param")).checktable();
                f.index.script = load(globals(), "xmag_reload_logic").checktable();
            }
            f.holder.reloadStateType = StateType.EMPTY_RELOAD_FEEDING;
            f.holder.reloadTimestamp = System.currentTimeMillis() - 100000;
            f.gun.tickReload(f.holder, f.stack, f.shooter);
            check(f.gun.chamber && f.gun.magazine == 1 && AmmoSourceRegistry.available == 0,
                    "stale empty reload must not discard a magazine round when chamber is already occupied: " + scripted);
        }
    }

    private static void defaultAndScriptedBolt() throws Exception {
        Fixture f = new Fixture();
        f.index.data.bolt = Bolt.MANUAL_ACTION;
        f.index.data.boltTime = 10;
        f.index.data.boltFeedTime = 5;
        f.gun.magazine = 2;
        f.holder.isBolting = true;
        f.holder.boltTimestamp = System.currentTimeMillis() + 10000;
        check(f.gun.startBolt(f.holder, f.stack, f.shooter) && f.gun.tickBolt(f.holder, f.stack, f.shooter)
                && f.gun.magazine == 2 && !f.gun.chamber, "default bolt waits for feed point");
        f.holder.boltTimestamp = System.currentTimeMillis() - 6000;
        check(f.gun.tickBolt(f.holder, f.stack, f.shooter) && f.gun.magazine == 1 && f.gun.chamber,
                "default bolt moves one magazine round at feed point");
        check(f.gun.tickBolt(f.holder, f.stack, f.shooter) && f.gun.magazine == 1,
                "a chambered round prevents repeated feed");
        f.holder.boltTimestamp = System.currentTimeMillis() - 20000;
        check(!f.gun.tickBolt(f.holder, f.stack, f.shooter), "default bolt finishes at action time");

        for (int budget : new int[]{0, 1}) {
            Fixture direct = new Fixture();
            direct.index.data.bolt = Bolt.MANUAL_ACTION;
            direct.gun.inventory = true;
            direct.holder.isBolting = true;
            direct.holder.boltTimestamp = System.currentTimeMillis() - 1000;
            AmmoSourceRegistry.available = budget;
            direct.gun.tickBolt(direct.holder, direct.stack, direct.shooter);
            check(direct.gun.chamber == (budget == 1) && AmmoSourceRegistry.available == 0
                    && AmmoSourceRegistry.debited == budget, "inventory-direct bolt requires actual supply: " + budget);
        }

        for (String name : List.of("m870", "spas_12", "kar98")) {
            for (int rounds : new int[]{-1, 0, 2}) {
                Fixture script = new Fixture();
                JsonObject data = JsonParser.parseString(Files.readString(PACK.resolve("data/guns/" + name + "_data.json"))).getAsJsonObject();
                String scriptId = data.get("script").getAsString().split(":", 2)[1];
                script.index.param = toLua(data.get("script_param")).checktable();
                script.index.script = load(globals(), scriptId).checktable();
                script.index.data.bolt = Bolt.MANUAL_ACTION;
                script.gun.magazine = rounds;
                script.holder.isBolting = true;
                script.holder.boltTimestamp = System.currentTimeMillis() + 10000;
                check(script.gun.startBolt(script.holder, script.stack, script.shooter)
                        && script.gun.tickBolt(script.holder, script.stack, script.shooter)
                        && script.gun.magazine == rounds && !script.gun.chamber, name + " waits for feed");
                script.holder.boltTimestamp = System.currentTimeMillis() - 10000;
                check(!script.gun.tickBolt(script.holder, script.stack, script.shooter), name + " finishes bolt");
                check(script.gun.chamber == (rounds > 0)
                        && script.gun.magazine == (rounds > 0 ? rounds - 1 : rounds),
                        name + " moves at most one existing round, including invalid negative count " + rounds);
                script.gun.tickBolt(script.holder, script.stack, script.shooter);
                check(script.gun.magazine == (rounds > 0 ? rounds - 1 : rounds), name + " repeated feed is inert");
            }
        }
    }

    private static void inventoryCooling() throws Exception {
        Gson gson = new Gson();
        check(gson.fromJson("{}", GunHeatData.class).getInventoryCoolingPerTick() == 0,
                "legacy heat data disables inventory cooling");
        JsonObject minigun = JsonParser.parseString(Files.readString(PACK.resolve("data/guns/minigun_data.json"))).getAsJsonObject();
        GunHeatData minigunHeat = gson.fromJson(minigun.get("heat"), GunHeatData.class);
        check(minigunHeat.getInventoryCoolingPerTick() == 3.25f,
                "shipped minigun cooling value is read by the production heat model");

        Fixture f = new Fixture();
        f.index.data.heat = minigunHeat;
        f.gun.heat = 10;
        f.gun.overheatLocked = true;
        ServerLevel level = new ServerLevel();
        Player player = new Player();
        player.hand = f.stack;
        f.gun.inventoryTick(f.stack, level, player, EquipmentSlot.MAINHAND);
        f.gun.inventoryTick(f.stack, level, new Entity(), null);
        check(f.gun.heat == 10 && f.gun.overheatLocked, "main-hand and non-player owners do not background-cool");
        player.hand = new ItemStack(new Object());
        f.gun.inventoryTick(f.stack, level, player, null);
        check(f.gun.heat == 6.75f && f.gun.overheatLocked, "inventory cooling ignores the held-gun delay");
        f.gun.inventoryTick(f.stack, level, player, EquipmentSlot.OFFHAND);
        check(f.gun.heat == 3.5f && f.gun.overheatLocked, "non-main-hand equipment cools when ticked");
        f.gun.inventoryTick(f.stack, level, player, null);
        check(f.gun.heat == 0.25f && f.gun.overheatLocked, "locked until heat reaches zero");
        f.gun.inventoryTick(f.stack, level, player, null);
        check(f.gun.heat == 0 && !f.gun.overheatLocked, "cooling clamps and clears overheat at zero");
        f.gun.overheatLocked = true;
        f.gun.inventoryTick(f.stack, level, player, null);
        check(!f.gun.overheatLocked, "a zero-heat lock clears on a valid cooling tick");

        for (String value : List.of("0", "-1", "\"NaN\"", "\"Infinity\"")) {
            f.index.data.heat = gson.fromJson("{\"inventory_cooling_per_tick\":" + value + "}", GunHeatData.class);
            f.gun.heat = 5;
            f.gun.overheatLocked = true;
            f.gun.inventoryTick(f.stack, level, player, null);
            check(f.gun.heat == 5 && f.gun.overheatLocked, "non-positive or non-finite cooling is inert: " + value);
        }
        f.index.data.heat = null;
        f.gun.inventoryTick(f.stack, level, player, null);
        check(f.gun.heat == 5 && f.gun.overheatLocked, "missing heat data is inert");
        TimelessAPI.index = null;
        f.gun.inventoryTick(f.stack, level, player, null);
        check(f.gun.heat == 5 && f.gun.overheatLocked, "missing gun index is inert");
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("fuel")) { defaultFuelCapacity(); return; }
        if (args.length == 1 && args[0].equals("rebind")) { defaultReloadRejectsReboundTarget(); return; }
        defaultFuelCapacity();
        defaultReloadRejectsReboundTarget();
        inventoryCooling();
        transferBoundaries();
        rebindRetainsPaidRounds();
        staleEmptyReloadDoesNotDiscardChamber();
        defaultAndScriptedBolt();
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
