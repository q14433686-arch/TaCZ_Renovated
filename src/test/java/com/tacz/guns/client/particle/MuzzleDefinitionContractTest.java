package com.tacz.guns.client.particle;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.tacz.guns.client.particle.bedrock.particle.data.ParticleEffectDefinition;
import com.tacz.guns.client.particle.bedrock.particle.data.ParticleEffectDeserializer;
import com.tacz.guns.client.particle.bedrock.particle.runtime.ParticleEmitterInstance;
import com.tacz.guns.client.particle.bedrock.particle.runtime.ParticleMolangEnvironment;
import com.tacz.guns.client.resource.pojo.display.gun.MuzzleFlash;
import com.tacz.guns.resource.pojo.data.attachment.AttachmentData;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless smoke contract: execute shipped Snowstorm/Molang definitions and the production
 * per-shot bindings. This exercises simulation, not GPU submission or an in-game muzzle locator.
 */
class MuzzleDefinitionContractTest {
    private static final Gson GSON = new Gson();
    private static final Path SMOKE_RESOURCE = Path.of("src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/particle_definitions/muzzle_flash_smoke.particle.json");

    private static Path resourcePath() {
        Path candidate = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (int depth = 0; depth < 8 && candidate != null; depth++, candidate = candidate.getParent()) {
            Path resource = candidate.resolve(SMOKE_RESOURCE);
            if (Files.isRegularFile(resource)) return resource;
        }
        throw new AssertionError("Cannot locate shipped smoke definition from " + System.getProperty("user.dir"));
    }

    private static MuzzleEffectParameters shot(String attachmentJson) {
        var flash = GSON.fromJson("{\"type\":\"renew\",\"initial_speed_scale\":1.5}", MuzzleFlash.class);
        var muzzle = GSON.fromJson(attachmentJson, AttachmentData.class);
        return MuzzleEffectParameters.resolve(flash, muzzle, false);
    }

    private static ParticleEffectDefinition smokeDefinition() throws Exception {
        var json = JsonParser.parseString(Files.readString(resourcePath()));
        return new ParticleEffectDeserializer().parse(json, new ParticleMolangEnvironment());
    }

    @Test
    void firstPersonFlashLightIsBoundToTheShotWindowAndMatchingEffect() {
        var parameters = new MuzzleEffectParameters(Identifier.parse("tacz:test_flash"), null,
                null, null, 1, 15, true, 1, 1, 15, null);
        assertTrue(MuzzleParticleDispatcher.shouldLightFirstPerson(100, 100, parameters, true, true));
        assertTrue(MuzzleParticleDispatcher.shouldLightFirstPerson(100, 150, parameters, true, true));
        assertFalse(MuzzleParticleDispatcher.shouldLightFirstPerson(100, 151, parameters, true, true));
        assertFalse(MuzzleParticleDispatcher.shouldLightFirstPerson(101, 100, parameters, true, true));
        assertFalse(MuzzleParticleDispatcher.shouldLightFirstPerson(100, 110, parameters, false, true));
        assertFalse(MuzzleParticleDispatcher.shouldLightFirstPerson(100, 110, parameters, true, false));
        assertFalse(MuzzleParticleDispatcher.shouldLightFirstPerson(100, 110,
                new MuzzleEffectParameters(null, null, null, null, 0, 15, true, 0, 1, 15, null), true, true));
    }

    @Test
    void flashLightRaisesOnlyTheBlockColumnWithoutDarkeningBrightScenes() {
        int sky = 6 << 20;
        assertEquals(sky | (10 << 4), MuzzleEffectParameters.raisePackedBlockLight(sky, 15));
        assertEquals(sky | (12 << 4), MuzzleEffectParameters.raisePackedBlockLight(sky | (5 << 4), 15));
        assertEquals(sky | (14 << 4), MuzzleEffectParameters.raisePackedBlockLight(sky | (14 << 4), 3));
        assertEquals(sky | (3 << 4), MuzzleEffectParameters.raisePackedBlockLight(sky, 3));
    }

    @Test
    void attachmentModifiersReachActualEmitterBindingsAndGateOnlyTheirOwnEffects() {
        var tuned = shot("""
                {"flash_hider":0,"smoke_hider":0.4,"smoke_count_scale":8,"smoke_speed_scale":2.5,
                 "smoke_directions":{"plane_angle":90,"out_angle":0},"smoke_spread_angle":0}
                """);
        assertFalse(tuned.hasFlash());
        assertTrue(tuned.smokeEnabled());
        assertEquals(0.4f, tuned.smokeSize(), 1e-6f);
        assertEquals(3.75f, tuned.smokeSpeed(), 1e-6f);
        assertEquals(120f, tuned.smokeCount(), 1e-6f);

        var environment = new ParticleMolangEnvironment();
        tuned.bindSmoke(environment);
        assertEquals(0.4, environment.eval("v.smoke_size"), 1e-6);
        assertEquals(3.75, environment.eval("v.smoke_vel"), 1e-6);
        assertEquals(120, environment.eval("v.smoke_count"), 1e-6);
        assertEquals(1, environment.eval("v.smoke_dir_n"), 1e-6);
        assertEquals(-1, environment.eval("v.smoke_dir0_y"), 1e-6);

        for (String field : new String[]{"smoke_hider", "smoke_speed_scale", "smoke_count_scale"}) {
            var disabled = shot("{\"" + field + "\":0}");
            assertFalse(disabled.smokeEnabled(), field);
            assertTrue(disabled.hasFlash(), field);
        }
    }

    @Test
    void shippedSmokeDefinitionSimulatesScaledWorldParticles() throws Exception {
        var definition = smokeDefinition();
        for (boolean tuned : new boolean[]{false, true}) {
            var effect = tuned
                    ? shot("{\"flash_hider\":0,\"smoke_hider\":0.4,\"smoke_count_scale\":8,\"smoke_speed_scale\":2.5,\"smoke_directions\":{\"plane_angle\":90,\"out_angle\":0},\"smoke_spread_angle\":0}")
                    : shot("{}");
            var environment = new ParticleMolangEnvironment();
            effect.bindSmoke(environment);
            var emitter = new ParticleEmitterInstance(definition, environment);
            emitter.disableFPMode();
            emitter.setEmitterTransform(new Matrix4f(), new Matrix4f());
            emitter.tick(.05f);

            int count = emitter.getParticleCount();
            assertTrue(tuned ? count >= 30 && count <= 120 : count >= 3 && count <= 15, "count=" + count);
            for (var particle : emitter.getParticles()) {
                assertEquals((tuned ? .4f : 1f) * .1f * (.8f + .4f * particle.random2), particle.width, .0001f);
                assertEquals(particle.width, particle.height, .0001f);
                assertEquals(tuned ? 22.5 : 9,
                        Math.sqrt(particle.vx * particle.vx + particle.vy * particle.vy + particle.vz * particle.vz), .001);
                if (tuned) assertEquals(-22.5f, particle.vy, .001f);
                assertTrue(particle.worldSpace);
            }
        }
    }

    @Test
    void shippedSmokeConeUsesPerParticleAxisAndBothTangentVectors() throws Exception {
        var effect = shot("""
                {"smoke_directions":[{"plane_angle":0,"out_angle":90},{"plane_angle":90,"out_angle":0}],
                 "smoke_spread_angle":40,"smoke_count_scale":8}
                """);
        var environment = new ParticleMolangEnvironment();
        effect.bindSmoke(environment);
        var emitter = new ParticleEmitterInstance(smokeDefinition(), environment);
        emitter.disableFPMode();
        emitter.tick(.05f);
        assertTrue(emitter.getParticleCount() >= 30);

        for (var particle : emitter.getParticles()) {
            double axial = 1 - particle.random3 * (1 - Math.cos(Math.toRadians(40)));
            double radial = Math.sqrt(1 - axial * axial);
            double theta = 2 * Math.PI * particle.random4;
            double u = radial * Math.cos(theta);
            double v = radial * Math.sin(theta);
            boolean forward = particle.random1 < .5f;
            assertEquals(9 * u, particle.vx, .001);
            assertEquals(9 * (forward ? -v : -axial), particle.vy, .001);
            assertEquals(9 * (forward ? -axial : v), particle.vz, .001);
        }
    }
}
