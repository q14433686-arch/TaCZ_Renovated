package com.tacz.guns.item;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;
import com.tacz.guns.api.entity.ReloadState;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Real bundled LuaJ running the actual pack script, with a deliberately isolated Java API fixture. */
final class LuaReloadFixture {
    static final int NOT_RELOADING = ReloadState.StateType.NOT_RELOADING.ordinal();
    static final int EMPTY_FEEDING = ReloadState.StateType.EMPTY_RELOAD_FEEDING.ordinal();
    static final int EMPTY_FINISHING = ReloadState.StateType.EMPTY_RELOAD_FINISHING.ordinal();
    static final int TACTICAL_FEEDING = ReloadState.StateType.TACTICAL_RELOAD_FEEDING.ordinal();
    private static final Path SCRIPTS = Path.of("src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/scripts");
    final LuaValue script;
    final ModernKineticGunScriptAPI api;
    final LuaValue luaApi;

    LuaReloadFixture(String scriptName, ModernKineticGunScriptAPI api) throws IOException {
        this.api = api;
        this.luaApi = CoerceJavaToLua.coerce(api);
        Globals globals = LuaGlobalsFixture.create();
        for (var state : ReloadState.StateType.values()) globals.set(state.name(), state.ordinal());
        try (var reader = Files.newBufferedReader(SCRIPTS.resolve(scriptName + ".lua"))) {
            script = globals.load(reader, scriptName).call();
        }
    }
    boolean start() { return script.get("start_reload").call(luaApi).toboolean(); }
    Varargs tick(long time) {
        api.reloadTime = time;
        return script.get("tick_reload").invoke(luaApi);
    }
    void interrupt(long time) {
        api.reloadTime = time;
        script.get("interrupt_reload").call(luaApi);
    }
    static LuaTable shotgunParams() {
        var params = new LuaTable();
        params.set("intro_empty", LuaValue.valueOf(.5));
        params.set("intro", LuaValue.valueOf(.5));
        params.set("loop", LuaValue.valueOf(.2));
        params.set("ending", LuaValue.valueOf(.2));
        params.set("intro_empty_feed", LuaValue.valueOf(.1));
        params.set("loop_feed", LuaValue.valueOf(.1));
        return params;
    }
    static LuaTable taurusParams() {
        var params = new LuaTable();
        params.set("intro", LuaValue.valueOf(.1));
        params.set("loop", LuaValue.valueOf(.2));
        params.set("loop_feed", LuaValue.valueOf(.1));
        params.set("ending", LuaValue.valueOf(.2));
        params.set("unload_time", LuaValue.valueOf(.05));
        return params;
    }
    static LuaTable xmagParams() {
        var params = new LuaTable();
        for (String kind : new String[]{"reload", "empty"}) {
            for (int level = 0; level <= 3; level++) {
                String prefix = kind + (level == 0 ? "" : "_xmag_" + level);
                params.set(prefix + "_feed", LuaValue.valueOf(.1));
                params.set(prefix + "_cooldown", LuaValue.valueOf(.5));
            }
        }
        return params;
    }
}
