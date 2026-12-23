package com.tacz.guns.resource.modifier;

import com.tacz.guns.GunMod;
import org.luaj.vm2.*;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.Bit32Lib;
import org.luaj.vm2.lib.PackageLib;
import org.luaj.vm2.lib.StringLib;
import org.luaj.vm2.lib.TableLib;
import org.luaj.vm2.lib.jse.JseBaseLib;
import org.luaj.vm2.lib.jse.JseMathLib;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.StringReader;
import java.util.Locale;

/**
 * 配件内联函数的编译与执行。每个已编译表达式使用独立环境，避免不同配件/世界共享可写全局。
 *
 * <p>Ported from the sister line's {@code AttachmentScriptManager} ({@code 05232859}). luaj
 * adaptation: the sister line uses the Figura fork's {@code jse.JseStringLib}; this line bundles
 * upstream luaj-jse-3.0.1 whose equivalent is {@code org.luaj.vm2.lib.StringLib} (same substitution
 * {@code ScriptManager} already documents). Unsafe globals (collectgarbage/dofile/loadfile/load/
 * print/getmetatable) are nil'd and package/io/os/luajava/debug/coroutine are not loaded.</p>
 */
public final class AttachmentScriptManager {
    private static final String[] UNSAFE_GLOBALS = {
            // Sister blocks dynamic-code execution + introspection. PackageLib is loaded only because
            // upstream luaj's Bit32Lib.call needs it; require/searchpath are nil'd so attachment
            // scripts still cannot load modules (the sister line excludes PackageLib entirely).
            "collectgarbage", "dofile", "loadfile", "load", "print", "getmetatable", "require", "searchpath"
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
        // JseBaseLib (not lib.BaseLib) + LoadState.install before LuaC — the load pattern this
        // line's ScriptManager proves on upstream luaj-jse-3.0.1; lib.BaseLib without LoadState
        // makes Bit32Lib.call fail with "attempt to index ? (a nil value)".
        globals.load(new JseBaseLib());
        // PackageLib precedes Bit32Lib: upstream luaj-jse-3.0.1's Bit32Lib.call indexes a value
        // PackageLib establishes (the Figura fork sister uses does not require this — version drift).
        globals.load(new PackageLib());
        globals.load(new Bit32Lib());
        globals.load(new TableLib());
        globals.load(new StringLib());
        globals.load(new JseMathLib());
        // 不加载 package、io、os、luajava、debug 或 coroutine，也不提供动态加载入口（姊妹沙箱语义）。
        for (String name : UNSAFE_GLOBALS) {
            globals.set(name, LuaValue.NIL);
        }
        LoadState.install(globals);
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