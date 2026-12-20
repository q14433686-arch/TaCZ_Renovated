package com.tacz.guns.resource.pojo.data.gun;

import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Distinct OEM roles: installable choices, initial attachment, and empty-slot display. */
public record BuiltInAttachment(List<Identifier> getAttachments, @Nullable Identifier getDefaultAttachment,
                                @Nullable Identifier getDisplayAttachment, boolean isShowIcon) {
    public BuiltInAttachment {
        getAttachments = List.copyOf(getAttachments);
    }
}
