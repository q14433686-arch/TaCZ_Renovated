package com.tacz.guns.resource.modifier;

/**
 * Standalone regression for the attachment inline-Lua sandbox (pure luaj, no Minecraft/FML).
 * Valid scripts only — erroring scripts would log via {@code GunMod} (a project class) and pull
 * the loader, which a standalone harness cannot provide.
 */
public final class AttachmentScriptManagerTest {
    public static void main(String[] args) {
        check(AttachmentScriptManager.compile(null) == null, "null script compiles to null");
        check(AttachmentScriptManager.compile("") == null, "empty script compiles to null");

        AttachmentScriptManager.CompiledScript script = AttachmentScriptManager.compile("y = x * 2 + r");
        check(script != null, "valid script compiles");
        double r1 = script.eval(5, 3);
        check(r1 == 13.0, "y = x*2 + r at x=5 r=3 -> 13, got " + r1);

        AttachmentScriptManager.CompiledScript floor = AttachmentScriptManager.compile("y = math.floor(x)");
        check(floor != null, "math-lib script compiles");
        double r2 = floor.eval(2.7, 0);
        check(r2 == 2.0, "math.floor(2.7) -> 2, got " + r2);

        // y never assigned -> NIL -> falls back to the input value.
        AttachmentScriptManager.CompiledScript noY = AttachmentScriptManager.compile("x = x");
        check(noY != null, "no-y script compiles");
        double r3 = noY.eval(7, 0);
        check(r3 == 7.0, "unset y falls back to input, got " + r3);

        // Each compiled expression gets an independent environment (no shared writable globals).
        AttachmentScriptManager.CompiledScript a = AttachmentScriptManager.compile("y = x + r");
        AttachmentScriptManager.CompiledScript b = AttachmentScriptManager.compile("y = x - r");
        double ra = a.eval(10, 4);
        double rb = b.eval(10, 4);
        check(ra == 14.0 && rb == 6.0, "independent environments: a=14 b=6, got a=" + ra + " b=" + rb);

        System.out.println("PASS: attachment inline-Lua sandbox (compile, eval, math lib, independent environments)");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            System.err.println("FAIL: " + message);
            System.exit(1);
        }
    }
}