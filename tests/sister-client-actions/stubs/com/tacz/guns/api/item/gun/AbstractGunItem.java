package com.tacz.guns.api.item.gun;
import com.tacz.guns.api.item.IGun;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
public abstract class AbstractGunItem implements IGun {
    public abstract boolean canReload(LocalPlayer player, ItemStack stack);
}
