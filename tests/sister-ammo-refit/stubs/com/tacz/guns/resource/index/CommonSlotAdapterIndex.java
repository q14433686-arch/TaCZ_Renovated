package com.tacz.guns.resource.index;

import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.resources.Identifier;

/** Type-only double for the refit settlement tests, which never select an adapter. */
public class CommonSlotAdapterIndex {
    public AttachmentType getSlot() {
        return AttachmentType.NONE;
    }

    public boolean allowsAttachment(Identifier attachmentId) {
        return false;
    }
}
