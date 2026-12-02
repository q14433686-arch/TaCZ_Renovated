package com.tacz.guns.resource.pojo.data.gun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import java.util.EnumMap;
import java.util.Map;
public final class GunData {
    public final Map<AttachmentType, BuiltInAttachment> options = new EnumMap<>(AttachmentType.class);
    public Map<AttachmentType, BuiltInAttachment> getBuiltInAttachmentOptions() { return options; }
    public java.util.List<com.tacz.guns.api.item.gun.FireMode> getFireModeSet() {
        return java.util.List.of(com.tacz.guns.api.item.gun.FireMode.SEMI);
    }
}
