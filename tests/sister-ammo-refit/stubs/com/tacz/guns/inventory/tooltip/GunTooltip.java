package com.tacz.guns.inventory.tooltip;
import com.tacz.guns.api.item.IGun; import com.tacz.guns.resource.index.CommonGunIndex; import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack; import net.minecraft.world.inventory.tooltip.TooltipComponent;
public class GunTooltip implements TooltipComponent { public GunTooltip(ItemStack stack,IGun gun,Identifier ammo,CommonGunIndex index){} }
