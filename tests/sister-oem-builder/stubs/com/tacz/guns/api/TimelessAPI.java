package com.tacz.guns.api;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.resources.Identifier;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
public final class TimelessAPI {
    public static final Map<Identifier, CommonGunIndex> GUNS = new HashMap<>();
    public static final Map<Identifier, AttachmentType> PARTS = new HashMap<>();
    public static Optional<CommonGunIndex> getCommonGunIndex(Identifier id) { return Optional.ofNullable(GUNS.get(id)); }
    public static Optional<com.tacz.guns.resource.index.CommonAttachmentIndex> getCommonAttachmentIndex(Identifier id) {
        return Optional.ofNullable(PARTS.get(id)).map(com.tacz.guns.resource.index.CommonAttachmentIndex::new);
    }
}
