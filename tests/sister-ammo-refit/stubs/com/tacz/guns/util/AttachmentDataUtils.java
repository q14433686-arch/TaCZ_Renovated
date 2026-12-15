package com.tacz.guns.util;
import net.minecraft.world.item.ItemStack; import com.tacz.guns.resource.pojo.data.gun.GunData;
public class AttachmentDataUtils { public static int getAmmoCountWithAttachment(ItemStack stack,GunData data){return data.max;} }
