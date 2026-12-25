package com.tacz.guns.client.render.scope;

import com.tacz.guns.config.ClientConfig;
import com.tacz.guns.config.client.RenderConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Real NeoForge config definition; does not load Minecraft or render a frame. */
class ScopeThermalConfigTest {
    @Test void experimentalCompensationDefaultsOnAndDoesNotRequireARestart() {
        assertNotNull(ClientConfig.spec);
        var value = RenderConfig.SCOPE_THERMAL_EXPERIMENTAL_DEPTH_COMPENSATION;
        assertEquals(List.of("render", "ScopeThermalExperimentalDepthCompensation"), value.getPath());
        assertTrue(value.getDefault());
        assertEquals(ModConfigSpec.RestartType.NONE, value.getSpec().restartType());
        assertTrue(value.getSpec().getComment().contains("occluders"));
    }
}
