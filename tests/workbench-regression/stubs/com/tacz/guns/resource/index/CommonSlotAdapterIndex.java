package com.tacz.guns.resource.index;

import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.resource.ICommonResourceProvider;
import com.tacz.guns.resource.pojo.SlotAdapterIndexPOJO;
import net.minecraft.resources.Identifier;

/** Type-only double: the workbench/sync tests never resolve an adapter. */
public class CommonSlotAdapterIndex {
    private CommonSlotAdapterIndex() {
    }

    public static CommonSlotAdapterIndex getInstance(SlotAdapterIndexPOJO pojo,
                                                     ICommonResourceProvider resources) {
        return new CommonSlotAdapterIndex();
    }

    public SlotAdapterIndexPOJO getPojo() { return null; }

    public AttachmentType getSlot() { return AttachmentType.NONE; }

    public boolean allowsAttachment(Identifier attachmentId) { return false; }
}
