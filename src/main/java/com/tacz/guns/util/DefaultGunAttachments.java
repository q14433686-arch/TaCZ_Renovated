package com.tacz.guns.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;

/** Pack defaults are opt-in at gun-creation sites, not retroactive on existing guns. */
public final class DefaultGunAttachments {
    private DefaultGunAttachments() { }

    public static EnumMap<AttachmentType, Identifier> defaults(Identifier gunId) {
        EnumMap<AttachmentType, Identifier> result = new EnumMap<>(AttachmentType.class);
        if (gunId == null) return result;
        TimelessAPI.getCommonGunIndex(gunId).ifPresent(index ->
                index.getGunData().getBuiltInAttachmentOptions().forEach((type, option) -> {
                    if (type != null && type != AttachmentType.NONE && option != null
                            && option.getDefaultAttachment() != null) {
                        result.put(type, option.getDefaultAttachment());
                    }
                }));
        return result;
    }
}
