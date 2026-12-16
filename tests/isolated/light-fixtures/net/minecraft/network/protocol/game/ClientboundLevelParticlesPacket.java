package net.minecraft.network.protocol.game; import net.minecraft.core.particles.ParticleTypes.Effect;
public record ClientboundLevelParticlesPacket(Effect particle,int count,double x,double y,double z) {}
