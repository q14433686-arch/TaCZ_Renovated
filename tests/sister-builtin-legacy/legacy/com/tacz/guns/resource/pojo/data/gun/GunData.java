package com.tacz.guns.resource.pojo.data.gun;

import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.resources.Identifier;
import java.util.Map;

/** Frozen API shape used only when compiling the old-addon fixture. */
public class GunData {
    public Map<AttachmentType, Identifier> getBuiltInAttachments() { return null; }
}
