package net.minecraft.world.entity;

import java.util.Random;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class LivingEntity extends Entity {
    public boolean burning;
    public int fireTicks;
    public MobEffectInstance flammable;
    public boolean disablesBlocking;
    public int equipmentBreaks;
    private final Random random = new Random(42);
    private final Level level = new Level(false);
    public boolean isOnFire() { return burning; }
    public int getRemainingFireTicks() { return fireTicks; }
    public void setRemainingFireTicks(int ticks) { fireTicks = ticks; }
    public MobEffectInstance getEffect(Holder<MobEffect> effect) { return flammable; }
    public Level level() { return level; }
    public ItemStack getMainHandItem() { return ItemStack.EMPTY; }
    public double getX() { return position.x; }
    public double getY() { return position.y; }
    public double getZ() { return position.z; }
    public Object getSoundSource() { return this; }
    public Random getRandom() { return random; }
    public void onEquippedItemBroken(ItemStack stack, EquipmentSlot slot) { equipmentBreaks++; }
}
