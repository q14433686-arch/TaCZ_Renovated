package com.tacz.guns.api.item;
import net.minecraft.world.item.ItemStack; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.Identifier; import com.tacz.guns.api.item.attachment.AttachmentType; import com.tacz.guns.api.item.gun.FireMode;
public interface IGun {
 static IGun getIGunOrNull(ItemStack stack){return stack.getItem() instanceof IGun gun?gun:null;}
 Identifier getGunId(ItemStack stack); default Identifier getGunDisplayId(ItemStack stack){return getGunId(stack);}
 int getCurrentAmmoCount(ItemStack stack); void setCurrentAmmoCount(ItemStack stack,int count);
 boolean useDummyAmmo(ItemStack stack); int getDummyAmmoAmount(ItemStack stack); void addDummyAmmoAmount(ItemStack stack,int count);
 default void setDummyAmmoAmount(ItemStack stack,int count) { } default boolean hasMaxDummyAmmo(ItemStack stack) { return false; }
 default int getMaxDummyAmmoAmount(ItemStack stack) { return Integer.MAX_VALUE; }
 default boolean hasBulletInBarrel(ItemStack stack) { return false; } default void setBulletInBarrel(ItemStack stack,boolean bullet) { }
 void dropAllAmmo(Player player,ItemStack stack); boolean allowAttachment(ItemStack gun,ItemStack attachment);
 boolean allowAttachmentType(ItemStack gun,AttachmentType type); boolean useInventoryAmmo(ItemStack gun);
 boolean hasInventoryAmmo(LivingEntity shooter,ItemStack gun,boolean check);
 default boolean hasHeatData(ItemStack gun){return false;} default float lerpRPM(ItemStack gun){return 1;}
 default FireMode getFireMode(ItemStack gun){return FireMode.SEMI;}
 default boolean hasAttachmentLock(ItemStack gun){return false;} ItemStack getAttachment(ItemStack gun,AttachmentType type);
 void installAttachment(ItemStack gun,ItemStack attachment); void unloadAttachment(ItemStack gun,AttachmentType type);
}
