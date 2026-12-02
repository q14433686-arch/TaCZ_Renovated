package com.tacz.guns.api.item;
import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
public interface IAttachment {
    static IAttachment getIAttachmentOrNull(ItemStack stack) {
        return stack.getItem() instanceof IAttachment item ? item : null;
    }
    void setAttachmentId(ItemStack stack, Identifier id);
    Identifier getAttachmentId(ItemStack stack);
    AttachmentType getType(ItemStack stack);
}
