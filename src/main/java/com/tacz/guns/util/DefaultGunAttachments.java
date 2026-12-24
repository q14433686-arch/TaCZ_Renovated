package com.tacz.guns.util;

import com.google.common.collect.Maps;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;

/**
 * 1.2.0 builtin/OEM 配件默认值：取枪包 builtin_attachments 的 default_attached（初始配件）。
 * 与姊妹线 TaCZ_Refabricated_Unofficial 同名类逐字对齐（唯一适配：getBuiltInAttachments()）。
 */
public final class DefaultGunAttachments {
    private DefaultGunAttachments() {
    }

    public static EnumMap<AttachmentType, Identifier> defaults(Identifier gunId) {
        return TimelessAPI.getCommonGunIndex(gunId)
                .map(index -> {
                    EnumMap<AttachmentType, Identifier> defaults = Maps.newEnumMap(AttachmentType.class);
                    index.getGunData().getBuiltInAttachments().forEach((type, builtInAttachment) -> {
                        if (builtInAttachment == null) return;
                        Identifier defaultAttachment = builtInAttachment.getDefaultAttachment();
                        if (defaultAttachment != null) {
                            defaults.put(type, defaultAttachment);
                        }
                    });
                    return defaults;
                })
                .orElseGet(() -> Maps.newEnumMap(AttachmentType.class));
    }
}