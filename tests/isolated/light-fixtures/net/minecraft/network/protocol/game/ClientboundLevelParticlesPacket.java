package net.minecraft.network.protocol.game; import net.minecraft.core.particles.ParticleTypes.Effect;
public record ClientboundLevelParticlesPacket(Effect particle,int count,double x,double y,double z) {
    public Effect getParticle(){return particle;}
    public int getCount(){return count;}
    public double getX(){return x;}
    public double getY(){return y;}
    public double getZ(){return z;}
}
