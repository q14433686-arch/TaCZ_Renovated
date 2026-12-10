package com.tacz.guns.client.particle.bedrock.particle.data;

import com.google.gson.JsonParser;
import com.tacz.guns.client.particle.bedrock.particle.runtime.ParticleMolangEnvironment;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DefaultParticleDefinitionsTest {
    private static final Path RESOURCE_DIRECTORY = Path.of("src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/particle_definitions");

    private static Path resourceDirectory() {
        Path candidate = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (int depth = 0; depth < 8 && candidate != null; depth++, candidate = candidate.getParent()) {
            Path resources = candidate.resolve(RESOURCE_DIRECTORY);
            if (Files.isDirectory(resources)) {
                return resources;
            }
        }
        throw new AssertionError("Cannot locate shipped particle definitions from " + System.getProperty("user.dir"));
    }

    @Test
    void shippedRenewFlashAndSmokeDefinitionsAreValidJsonWithRequiredComponents() throws Exception {
        Path root = resourceDirectory();
        var flash = JsonParser.parseString(Files.readString(root.resolve("muzzle_flash.particle.json")))
                .getAsJsonObject().getAsJsonObject("particle_effect");
        var smoke = JsonParser.parseString(Files.readString(root.resolve("muzzle_flash_smoke.particle.json")))
                .getAsJsonObject().getAsJsonObject("particle_effect");

        assertEquals("tacz:muzzle_flash", flash.getAsJsonObject("description").get("identifier").getAsString());
        assertEquals("energy_swirl", flash.getAsJsonObject("description").getAsJsonObject("basic_render_parameters")
                .get("material").getAsString());
        assertEquals("tacz:muzzle_flash_smoke", smoke.getAsJsonObject("description").get("identifier").getAsString());
        for (var definition : new com.google.gson.JsonObject[]{flash, smoke}) {
            var components = definition.getAsJsonObject("components");
            assertTrue(components.has("minecraft:emitter_rate_instant"));
            assertTrue(components.has("minecraft:emitter_lifetime_once"));
            assertTrue(components.has("minecraft:particle_lifetime_expression"));
            assertTrue(components.has("minecraft:particle_appearance_billboard"));
        }

        var parser = new ParticleEffectDeserializer();
        var environment = new ParticleMolangEnvironment();
        var parsedFlash = parser.parse(JsonParser.parseString(Files.readString(root.resolve("muzzle_flash.particle.json"))), environment);
        var parsedSmoke = parser.parse(JsonParser.parseString(Files.readString(root.resolve("muzzle_flash_smoke.particle.json"))), environment);
        assertEquals("tacz:muzzle_flash", parsedFlash.getIdentifier().toString());
        assertEquals("tacz:muzzle_flash_smoke", parsedSmoke.getIdentifier().toString());
    }
}
