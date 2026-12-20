package com.tacz.guns.api.event.common;
import com.tacz.guns.api.LogicalSide;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
public class GunFinishReloadEvent {
    public final LivingEntity entity;
    public final ItemStack gunItemStack;
    public final LogicalSide logicalSide;
    public GunFinishReloadEvent(LivingEntity entity, ItemStack gunItemStack, LogicalSide side) {
        this.entity = entity;
        this.gunItemStack = gunItemStack;
        this.logicalSide = side;
    }
    public GunFinishReloadEvent(ItemStack stack, LogicalSide side) { this(null, stack, side); }
}
