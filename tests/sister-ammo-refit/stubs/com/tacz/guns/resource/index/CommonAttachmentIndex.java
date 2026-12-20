package com.tacz.guns.resource.index;
import com.tacz.guns.api.item.attachment.AttachmentType;
public record CommonAttachmentIndex(AttachmentType getType, int getSort) {
    public Pojo getPojo() { return new Pojo(); }
    public static final class Pojo { public boolean isBuiltinAttachment() { return false; } }
}
