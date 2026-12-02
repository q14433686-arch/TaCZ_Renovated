package com.tacz.guns.api.item;
import com.tacz.guns.api.item.attachment.AttachmentType; import net.minecraft.world.item.ItemStack; import net.minecraft.resources.Identifier;
public interface IAttachment {
 static IAttachment getIAttachmentOrNull(ItemStack stack){return stack.getItem() instanceof IAttachment item?item:null;}
 AttachmentType getType(ItemStack stack); Identifier getAttachmentId(ItemStack stack);
}
