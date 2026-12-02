package com.tacz.guns.api.item;

import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public interface IAttachment {
    static IAttachment getIAttachmentOrNull(ItemStack stack) {
        return stack != null && stack.getItem() instanceof IAttachment attachment ? attachment : null;
    }

    Identifier getAttachmentId(ItemStack stack);

    AttachmentType getType(ItemStack stack);

    void setAttachmentId(ItemStack stack, Identifier id);
}
