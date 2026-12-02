package com.tacz.guns.resource.index;

import com.tacz.guns.resource.ICommonResourceProvider;
import com.tacz.guns.resource.pojo.AttachmentVariantIndexPOJO;
import net.minecraft.resources.Identifier;

/** Type-only double: the workbench/sync tests never resolve a variant. */
public class CommonAttachmentVariantIndex {
    private CommonAttachmentVariantIndex() {
    }

    public static CommonAttachmentVariantIndex getInstance(AttachmentVariantIndexPOJO pojo,
                                                           ICommonResourceProvider resources) {
        return new CommonAttachmentVariantIndex();
    }

    public AttachmentVariantIndexPOJO getPojo() { return null; }

    public boolean appliesTo(Identifier attachmentId) { return false; }
}
