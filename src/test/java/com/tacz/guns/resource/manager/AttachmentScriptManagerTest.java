package com.tacz.guns.resource.manager;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AttachmentScriptManagerTest {
    @Test
    void evaluatesInputsAndRetainsTheSisterCaseNormalization() {
        var script = AttachmentScriptManager.compile("Y = X + R * 2");
        assertNotNull(script);
        assertEquals(11.0, script.eval(3.0, 4.0));
    }

    @Test
    void standardLibrariesAreInitializedWithTheVendoredLuaj() {
        var script = AttachmentScriptManager.compile(
                "y = string.len('abcd') + math.abs(-5) + bit32.band(6, 3) + #table.pack(1, 2)");
        assertNotNull(script);
        assertEquals(13.0, script.eval(0, 0));
    }

    @Test
    void temporaryLibraryBootstrapDoesNotExposePackageOrDynamicLoading() {
        var script = AttachmentScriptManager.compile("""
                if package == nil and require == nil and io == nil and os == nil
                   and luajava == nil and debug == nil and coroutine == nil
                   and load == nil and loadfile == nil and dofile == nil and getmetatable == nil
                then y = 42 else y = 0 end
                """);
        assertNotNull(script);
        assertEquals(42.0, script.eval(0, 0));
    }

    @Test
    void invalidOrEmptySourceIsRejected() {
        assertNull(AttachmentScriptManager.compile(null));
        assertNull(AttachmentScriptManager.compile(""));
        assertNull(AttachmentScriptManager.compile("if then"));
    }

    @Test
    void runtimeErrorsAndNonNumericResultsPreserveTheIncomingValue() {
        var failing = AttachmentScriptManager.compile("y = nonexistent_function()");
        var nonNumeric = AttachmentScriptManager.compile("y = 'not a number'");
        assertNotNull(failing);
        assertNotNull(nonNumeric);
        assertEquals(7.5, failing.eval(7.5, 0));
        assertEquals(7.5, nonNumeric.eval(7.5, 0));
    }

    @Test
    void nonFiniteResultsPreserveTheIncomingValue() {
        var nan = AttachmentScriptManager.compile("y = 0 / 0");
        var infinity = AttachmentScriptManager.compile("y = 1 / 0");
        assertNotNull(nan);
        assertNotNull(infinity);
        assertEquals(7.5, nan.eval(7.5, 0));
        assertEquals(7.5, infinity.eval(7.5, 0));
    }

    @Test
    void resultFromAnEarlierInvocationIsNotReused() {
        var script = AttachmentScriptManager.compile("if x > 0 then y = x * 2 end");
        assertNotNull(script);
        assertEquals(10.0, script.eval(5, 0));
        assertEquals(-3.0, script.eval(-3, 0));
    }

    @Test
    void separatelyCompiledScriptsDoNotShareTheirGlobals() {
        var first = AttachmentScriptManager.compile("counter = (counter or 0) + 1; y = counter");
        var second = AttachmentScriptManager.compile("counter = (counter or 0) + 1; y = counter");
        assertNotNull(first);
        assertNotNull(second);
        assertEquals(1.0, first.eval(0, 0));
        assertEquals(2.0, first.eval(0, 0));
        assertEquals(1.0, second.eval(0, 0));
        assertEquals(2.0, second.eval(0, 0));
    }
}
