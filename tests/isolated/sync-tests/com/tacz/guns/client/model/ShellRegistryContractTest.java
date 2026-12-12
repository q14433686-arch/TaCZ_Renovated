package com.tacz.guns.client.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Current extracted cacheShellOriginNodes method with fake model parts and shell renderers. */
class ShellRegistryContractTest {
    @Test void renderersCaptureEachActualNameAndIndexIndependently() {
        var rig = new ShellRegistryFixture();
        rig.add("shell", "shell"); rig.add("shell_1", "shell_1"); rig.add("shell_2", "shell_2");
        rig.scan();
        assertEquals(3, rig.shellRenderList.size());
        for (int i = 0; i < 3; i++) {
            String name = i == 0 ? "shell" : "shell_" + i;
            var renderer = rig.shellRenderList.get(i);
            assertEquals(name, renderer.name()); assertEquals(i, renderer.index()); assertSame(rig, renderer.owner());
            assertSame(renderer, rig.registrations.get(name).apply(new Object()));
        }
        assertNotSame(rig.shellRenderList.get(0), rig.shellRenderList.get(1));
    }

    @Test void numberingStopsAtTheFirstMissingNodeLikeProduction() {
        var rig = new ShellRegistryFixture(); rig.add("shell", "shell"); rig.add("shell_2", "shell_2"); rig.scan();
        assertEquals(1, rig.shellRenderList.size()); assertFalse(rig.registrations.containsKey("shell_2"));
    }

    @Test void withoutBaseShellNoRendererIsRegistered() {
        var rig = new ShellRegistryFixture(); rig.add("shell_1", "shell_1"); rig.scan();
        assertTrue(rig.shellRenderList.isEmpty()); assertTrue(rig.registrations.isEmpty());
    }
}
