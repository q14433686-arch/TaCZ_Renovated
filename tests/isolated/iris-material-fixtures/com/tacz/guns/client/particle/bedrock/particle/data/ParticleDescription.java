package com.tacz.guns.client.particle.bedrock.particle.data;
import net.minecraft.resources.Identifier;
public final class ParticleDescription {
    public enum Material { PARTICLES_OPAQUE, PARTICLES_ALPHA, PARTICLES_BLEND, ENERGY_SWIRL, PARTICLES_ADD, PARTICLES_EMISSIVE }
    public Identifier getTexture() { return Identifier.parse("tacz:fixture"); }
    public Material getMaterial() { return Material.PARTICLES_ADD; }
}
