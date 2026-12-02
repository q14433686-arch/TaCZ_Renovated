package net.minecraft.world.entity;
import com.tacz.guns.api.entity.IGunOperator;
/** Simulates the common LivingEntity Mixin's inherited operator entrypoint. */
public class LivingEntity implements IGunOperator {
    public int commonUnloads;
    @Override public void unloadAmmo() { commonUnloads++; }
}
