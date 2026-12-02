package com.tacz.guns.resource.pojo.data.gun;

import net.minecraft.resources.Identifier;
import java.util.List;

public record BuiltInAttachment(List<Identifier> getAttachments, Identifier getDefaultAttachment,
                                Identifier getDisplayAttachment, boolean isShowIcon) { }
