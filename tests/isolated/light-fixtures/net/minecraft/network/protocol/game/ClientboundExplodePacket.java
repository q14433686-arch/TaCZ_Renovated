package net.minecraft.network.protocol.game; import net.minecraft.world.phys.Vec3; import net.minecraft.core.particles.ParticleTypes.Effect;
public record ClientboundExplodePacket(Vec3 center,float radius,int blockCount,Effect explosionParticle) {}
