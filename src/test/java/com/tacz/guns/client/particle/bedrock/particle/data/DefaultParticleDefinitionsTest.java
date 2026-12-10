package com.tacz.guns.client.particle.bedrock.particle.data;

import com.google.gson.JsonParser;
import com.tacz.guns.client.particle.bedrock.particle.data.component.ParticleAppearanceBillboard;
import com.tacz.guns.client.particle.bedrock.particle.data.component.ParticleLifetimeExpression;
import com.tacz.guns.client.particle.bedrock.particle.runtime.ParticleMolangEnvironment;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DefaultParticleDefinitionsTest {
    private static final Path ROOT = Path.of("src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/particle_definitions");

    @Test
    void shippedRenewFlashAndSmokeDefinitionsParseAndCompileMolang() throws Exception {
        var parser = new ParticleEffectDeserializer();
        var molang = new ParticleMolangEnvironment();
        var flash = parser.parse(JsonParser.parseString(Files.readString(ROOT.resolve("muzzle_flash.particle.json"))), molang);
        var smoke = parser.parse(JsonParser.parseString(Files.readString(ROOT.resolve("muzzle_flash_smoke.particle.json"))), molang);

        assertEquals(Identifier.fromNamespaceAndPath("tacz", "muzzle_flash"), flash.getIdentifier());
        assertEquals(Identifier.fromNamespaceAndPath("tacz", "muzzle_flash_smoke"), smoke.getIdentifier());
        assertNotNull(flash.findComponent(ParticleAppearanceBillboard.class));
        assertNotNull(smoke.findComponent(ParticleAppearanceBillboard.class));
        assertNotNull(flash.findComponent(ParticleLifetimeExpression.class));
        assertNotNull(smoke.findComponent(ParticleLifetimeExpression.class));
        assertFalse(flash.emitterPreset().components().isEmpty());
        assertFalse(smoke.emitterPreset().components().isEmpty());
    }
}
