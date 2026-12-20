package net.minecraft.world.effect;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
public class MobEffect {
 public MobEffect() {}
 public MobEffect(MobEffectCategory category,int color) {}
 public boolean applyEffectTick(ServerLevel level,LivingEntity entity,int amplifier){return true;}
 public boolean shouldApplyEffectTickThisTick(int duration,int amplifier){return false;}
}
