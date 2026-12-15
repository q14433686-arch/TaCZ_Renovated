package com.tacz.guns.resource.pojo.data.gun;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacz.guns.resource.CommonAssetsManager;

/** Production gun-pack Gson and GunData; legacy packs omit both flags. */
public final class GunAimDataTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        Gson gson = CommonAssetsManager.GSON;
        GunData legacy = gson.fromJson("{}", GunData.class);
        check(!legacy.isForceAimExitOnReload() && !legacy.isForceAimExitOnBolt()
                && !legacy.blocksAim(true, true), "absent flags default to the legacy behavior");
        check(!legacy.isAllowAmmoUnload(), "scripted guns do not opt into quick unload by default");
        GunData optedIn = gson.fromJson("{\"allow_ammo_unload\":true}", GunData.class);
        check(optedIn.isAllowAmmoUnload()
                        && JsonParser.parseString(gson.toJson(optedIn)).getAsJsonObject().get("allow_ammo_unload").getAsBoolean(),
                "the explicit quick-unload opt-in survives the real Gson sync round trip");
        for (boolean reloadFlag : new boolean[]{false, true}) {
            for (boolean boltFlag : new boolean[]{false, true}) {
                String json = "{\"force_aim_exit_on_reload\":" + reloadFlag
                        + ",\"force_aim_exit_on_bolt\":" + boltFlag + "}";
                GunData gun = gson.fromJson(json, GunData.class);
                check(gun.isForceAimExitOnReload() == reloadFlag && gun.isForceAimExitOnBolt() == boltFlag,
                        "Gson reads the two independent flags");
                for (boolean reloading : new boolean[]{false, true}) {
                    for (boolean bolting : new boolean[]{false, true}) {
                        check(gun.blocksAim(reloading, bolting) == (reloadFlag && reloading || boltFlag && bolting),
                                "both gates implement the expected truth table");
                    }
                }
                JsonObject serialized = JsonParser.parseString(gson.toJson(gun)).getAsJsonObject();
                check(serialized.get("force_aim_exit_on_reload").getAsBoolean() == reloadFlag
                                && serialized.get("force_aim_exit_on_bolt").getAsBoolean() == boltFlag,
                        "flags survive Gson serialization for gun-pack sync");
            }
        }
        System.out.println("Production GunData aim flags passed real Gson round trips and truth tables");
    }
}
