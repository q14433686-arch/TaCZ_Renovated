package com.tacz.guns.resource.manager;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.network.CommonNetworkCache;
import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.resources.Identifier;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.ZeroArgFunction;
import java.util.Map;

/** Production index, loader and network cache using real Gson/LuaJ and game/resource doubles. */
public final class UnloadCapabilitySyncTest {
    private static final Identifier GUN = Identifier.fromNamespaceAndPath("fixture", "gun");
    private static final Identifier DATA = Identifier.fromNamespaceAndPath("fixture", "data");
    private static final Identifier SCRIPT = Identifier.fromNamespaceAndPath("fixture", "script");
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static JsonObject index(boolean claimed) {
        JsonObject object = new JsonObject();
        object.addProperty("type", "rifle"); object.addProperty("data", "fixture:data");
        object.addProperty("has_unload_ammo_script", claimed);
        return object;
    }
    private static CommonGunIndex client(String synced, String dataJson) {
        CommonNetworkCache cache = CommonNetworkCache.INSTANCE;
        cache.fromNetwork(Map.of(DataType.GUN_DATA, Map.of(DATA, dataJson),
                DataType.GUN_INDEX, Map.of(GUN, synced)));
        return cache.getGunIndex(GUN);
    }
    public static void main(String[] args) {
        CommonAssetsManager server = new CommonAssetsManager(); CommonAssetsManager.INSTANCE = server;
        GunData data = new GunData(); data.script = SCRIPT; server.data.put(DATA, data);
        LuaTable lua = new LuaTable(); server.scripts.put(SCRIPT, lua);
        GunIndexManager manager = new GunIndexManager(); JsonObject claimed = index(true);
        manager.apply(Map.of(GUN, claimed), null, null);
        CommonGunIndex serverIndex = manager.getData(GUN);
        check(serverIndex != null && !serverIndex.hasUnloadAmmoScript() && !serverIndex.canUnloadAmmo(),
                "the server rejects a pack's fake capability when no Lua function exists");
        String noFunction = manager.getNetworkCache().get(GUN);
        check(!JsonParser.parseString(noFunction).getAsJsonObject().get("has_unload_ammo_script").getAsBoolean()
                        && claimed.get("has_unload_ammo_script").getAsBoolean(),
                "network hint is overwritten on a copy without changing pack JSON");
        data.allow = true; // Contradict the synced client data to detect accidental server-global lookup.
        CommonGunIndex client = client(noFunction, "{\"script\":\"fixture:script\"}");
        check(client != null && !client.canUnloadAmmo() && client.getScript() == null
                        && !client.getGunData().isAllowAmmoUnload(),
                "integrated client decodes its own synced data, never server Lua or server GunData");
        data.allow = false;

        lua.set("unload_ammo", new ZeroArgFunction() { public LuaValue call() { return LuaValue.NIL; } });
        JsonObject denies = index(false);
        manager.apply(Map.of(GUN, denies), null, null);
        serverIndex = manager.getData(GUN);
        String hasFunction = manager.getNetworkCache().get(GUN);
        check(serverIndex.hasUnloadAmmoScript() && serverIndex.canUnloadAmmo()
                        && JsonParser.parseString(hasFunction).getAsJsonObject().get("has_unload_ammo_script").getAsBoolean()
                        && !denies.get("has_unload_ammo_script").getAsBoolean(),
                "a real Lua function overrides a false pack hint and is synchronized");
        client = client(hasFunction, "{\"script\":\"fixture:script\"}");
        check(client.hasUnloadAmmoScript() && client.canUnloadAmmo() && client.getScript() == null,
                "client receives capability, never the script table");

        lua.set("unload_ammo", LuaValue.valueOf("not a function"));
        manager.apply(Map.of(GUN, index(true)), null, null);
        check(!manager.getData(GUN).hasUnloadAmmoScript() && !manager.getData(GUN).canUnloadAmmo(),
                "non-function Lua values cannot enable unload");
        data.allow = true;
        manager.apply(Map.of(GUN, index(true)), null, null);
        check(!manager.getData(GUN).hasUnloadAmmoScript() && manager.getData(GUN).canUnloadAmmo(),
                "explicit script opt-in permits the default behavior without claiming a function");
        client = client(manager.getNetworkCache().get(GUN), "{\"script\":\"fixture:script\",\"allow_ammo_unload\":true}");
        check(client.canUnloadAmmo(), "explicit opt-in survives a synchronized client decode");

        client = client("{\"type\":\"rifle\",\"data\":\"fixture:data\"}", "{\"script\":\"fixture:script\"}");
        check(!client.hasUnloadAmmoScript() && !client.canUnloadAmmo(), "old server without a capability hint fails closed for scripts");
        client = client("{\"type\":\"rifle\",\"data\":\"fixture:data\"}", "{}");
        check(client.canUnloadAmmo(), "legacy unscripted gun remains unloadable");
        data.script = null; data.allow = false;
        manager.apply(Map.of(GUN, index(true)), null, null);
        check(!manager.getData(GUN).hasUnloadAmmoScript() && manager.getData(GUN).canUnloadAmmo(),
                "no script is distinct from a spoofed script capability");
        data.reload.infinite = true;
        check(!manager.getData(GUN).canUnloadAmmo(), "infinite feed is blocked regardless of script policy");
        data.reload.infinite = false; data.reload.type = FeedType.FUEL;
        check(!manager.getData(GUN).canUnloadAmmo(), "fuel feed is blocked");
        data.reload.type = FeedType.INVENTORY;
        check(!manager.getData(GUN).canUnloadAmmo(), "direct inventory feed is blocked");
        System.out.println("Production server/client unload-capability sync passed real Gson and LuaJ against resource doubles");
    }
}
