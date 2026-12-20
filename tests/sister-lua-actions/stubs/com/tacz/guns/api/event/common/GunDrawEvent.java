package com.tacz.guns.api.event.common;
import com.tacz.guns.api.LogicalSide;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
public class GunDrawEvent {
 public final ItemStack before, after;
 public GunDrawEvent(LivingEntity e, ItemStack before, ItemStack after, LogicalSide s) { this.before=before; this.after=after; }
}
