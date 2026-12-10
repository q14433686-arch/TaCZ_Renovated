package com.tacz.guns.client.particle.bedrock.particle.data;

import com.google.gson.Gson;
import com.tacz.guns.client.resource.pojo.display.gun.MuzzleFlash;
import com.tacz.guns.resource.pojo.data.attachment.AttachmentData;
import com.tacz.guns.client.particle.MuzzleEffectParameters;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MuzzleFlashSchemaTest {
    private static final Gson GSON = new Gson();

    @Test
    void renewTypeAndParticleTuningFieldsAreReadWithSafeDefaults() {
        var renew = GSON.fromJson("""
                {"type":"renew","initial_speed_scale":1.7,"smoke_scale":2.0,"smoke_particle_count":20}
                """, MuzzleFlash.class);
        assertTrue(renew.isRenew());
        assertEquals(1.7f, renew.getInitialSpeedScale());
        assertEquals(2f, renew.getSmokeScale());
        assertEquals(20f, renew.getSmokeParticleCount());
        assertNotNull(renew.getFirstPersonFlashId());
        assertNotNull(renew.getFirstPersonSmokeId());

        var defaults = GSON.fromJson("{}", MuzzleFlash.class);
        assertFalse(defaults.isRenew());
        assertEquals(1f, defaults.getInitialSpeedScale());
        assertEquals(0f, defaults.getSmokeScale());
        assertEquals(0f, defaults.getSmokeParticleCount());
    }

    @Test
    void effectParametersCombineDisplayDefaultsAndAttachmentMultipliers() {
        var flash = GSON.fromJson("""
                {"type":"renew","scale":1.5,"initial_speed_scale":2,"smoke_particle_count":12,"smoke_scale":0.8}
                """, MuzzleFlash.class);
        var attachment = GSON.fromJson("""
                {"flash_hider":0.5,"smoke_hider":0.25,"smoke_speed_scale":1.5,"smoke_count_scale":2}
                """, AttachmentData.class);
        var parameters = MuzzleEffectParameters.resolve(flash, attachment, false);
        assertNotNull(parameters);
        assertEquals(0.75f, parameters.flashScale());
        assertEquals(0.2f, parameters.smokeSize());
        assertEquals(3f, parameters.smokeSpeed());
        assertEquals(24f, parameters.smokeCount());
        assertTrue(parameters.smokeEnabled());
    }

    @Test
    void muzzleAttachmentModifiersAreFiniteAndDirectionsNormalize() {
        var data = GSON.fromJson("""
                {"flash_hider":0.5,"smoke_hider":0.4,"smoke_speed_scale":2.5,"smoke_count_scale":8,
                 "smoke_direction":[0,3,0],"smoke_spread":0}
                """, AttachmentData.class);
        assertEquals(.5f, data.getFlashHider());
        assertEquals(.4f, data.getSmokeHider());
        assertEquals(2.5f, data.getSmokeSpeedScale());
        assertEquals(8f, data.getSmokeCountScale());
        var direction = data.getSmokeDirectionConfig();
        assertNotNull(direction);
        assertArrayEquals(new float[]{0, 1, 0}, direction.directions()[0], 1e-6f);
        assertEquals(0f, direction.spread());

        var invalid = GSON.fromJson("{\"smoke_direction\":[0,0,0]}", AttachmentData.class);
        assertNull(invalid.getSmokeDirectionConfig());
    }
}
