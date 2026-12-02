package com.tacz.guns.api.item;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import com.tacz.guns.api.item.gun.FireMode;
public interface IGun {
    static IGun getIGunOrNull(ItemStack stack) { return stack.getItem() instanceof IGun gun ? gun : null; }
    static boolean mainHandHoldGun(LocalPlayer player) { return player.getMainHandItem().getItem() instanceof IGun; }
    Identifier getGunId(ItemStack stack);
    Identifier getGunDisplayId(ItemStack stack);
    FireMode getFireMode(ItemStack stack);
    boolean hasBulletInBarrel(ItemStack stack);
    boolean useInventoryAmmo(ItemStack stack);
    boolean useDummyAmmo(ItemStack stack);
    int getDummyAmmoAmount(ItemStack stack);
    boolean hasInventoryAmmo(LocalPlayer player, ItemStack stack, boolean check);
    int getCurrentAmmoCount(ItemStack stack);
    boolean isOverheatLocked(ItemStack stack);
}
