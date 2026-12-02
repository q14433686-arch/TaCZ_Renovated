package com.tacz.guns.api.item;
import net.minecraft.resources.Identifier; import net.minecraft.world.item.ItemStack;
public interface IAttachment { static IAttachment getIAttachmentOrNull(ItemStack stack){return null;} Identifier getAttachmentId(ItemStack stack); }
