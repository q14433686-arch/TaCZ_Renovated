package com.tacz.guns.resource.manager;

import com.tacz.guns.GunMod;
import org.luaj.vm2.*;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.BaseLib;
import org.luaj.vm2.lib.Bit32Lib;
import org.luaj.vm2.lib.StringLib;
import org.luaj.vm2.lib.TableLib;
import org.luaj.vm2.lib.jse.JseMathLib;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.StringReader;
import java.util.Locale;

/**
 * 配件内联函数的编译与执行。每个已编译表达式使用独立 globals；LuaJ 的字符串元表
 * 仍是 VM 级共享状态，这不是针对不可信代码的完整安全隔离。
 */
public final class AttachmentScriptManager {
    private static final String[] UNSAFE_GLOBALS = {
            "collectgarbage", "dofile", "loadfile", "load", "print", "getmetatable"
    };

    private AttachmentScriptManager() {
    }

    @Nullable
    public static CompiledScript compile(@Nullable String script) {
        if (script == null || script.isEmpty()) {
            return null;
        }
        try {
            Globals globals = secureStandardGlobals();
            Prototype prototype = globals.compilePrototype(
                    new StringReader(script.toLowerCase(Locale.ENGLISH)), "attachment_modifier");
            return new CompiledScript(prototype, globals);
        } catch (IOException | LuaError e) {
            GunMod.LOGGER.warn("Failed to compile attachment modifier function", e);
            return null;
        }
    }

    private static Globals secureStandardGlobals() {
        Globals globals = new Globals();
        globals.load(new BaseLib());
        // LuaJ 3.0.1 library initializers write into package.loaded. Supply only
        // the minimal table while loading; do not install PackageLib or expose
        // package/require to attachment scripts.
        LuaTable temporaryPackage = new LuaTable();
        temporaryPackage.set("loaded", new LuaTable());
        globals.set("package", temporaryPackage);
        globals.load(new Bit32Lib());
        globals.load(new TableLib());
        globals.load(new StringLib());
        globals.load(new JseMathLib());
        globals.set("package", LuaValue.NIL);
        // 不加载 PackageLib、io、os、luajava、debug 或 coroutine，也不提供动态加载入口。
        for (String name : UNSAFE_GLOBALS) {
            globals.set(name, LuaValue.NIL);
        }
        LuaC.install(globals);
        return globals;
    }

    public static final class CompiledScript {
        private final LuaClosure function;

        private final Globals globals;

        private CompiledScript(Prototype prototype, Globals globals) {
            this.globals = globals;
            this.function = new LuaClosure(prototype, globals);
        }

        public synchronized double eval(double value, double defaultValue) {
            globals.rawset("x", LuaValue.valueOf(value));
            globals.rawset("r", LuaValue.valueOf(defaultValue));
            globals.rawset("y", LuaValue.NIL);
            try {
                function.call();
                LuaValue result = globals.rawget("y");
                return result instanceof LuaNumber && Double.isFinite(result.todouble()) ? result.todouble() : value;
            } catch (LuaError e) {
                GunMod.LOGGER.warn("Failed to execute attachment modifier function", e);
                return value;
            }
        }
    }
}
