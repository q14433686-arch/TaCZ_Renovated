package com.tacz.guns.resource.pojo.data.recipe;
import java.util.EnumMap;
import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.resources.Identifier;
public final class GunResult {
 public int ammoCount;
 public final EnumMap<AttachmentType,Identifier> attachments = new EnumMap<>(AttachmentType.class);
 public int getAmmoCount() { return ammoCount; }
 public EnumMap<AttachmentType,Identifier> getAttachments() { return attachments; }
}
