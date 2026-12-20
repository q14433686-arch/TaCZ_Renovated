package com.tacz.guns.api.event.common;
import com.tacz.guns.api.LogicalSide;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
public class GunFirePostEvent {
    public final LivingEntity shooter;
    public final ItemStack gunItemStack;
    public final LogicalSide logicalSide;
    public GunFirePostEvent(LivingEntity shooter, ItemStack gunItemStack, LogicalSide side) {
        this.shooter = shooter;
        this.gunItemStack = gunItemStack;
        this.logicalSide = side;
    }
}
