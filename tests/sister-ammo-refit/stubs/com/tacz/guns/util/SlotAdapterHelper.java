package com.tacz.guns.util;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.resource.index.CommonSlotAdapterIndex;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

/** Selection-free double: no slot adapter is ever selected, so the gun's own allow tags decide. */
public final class SlotAdapterHelper {
    private SlotAdapterHelper() {
    }

    public static boolean allowsDirectAttachment(ItemStack gun, Identifier attachmentId) {
        IGun iGun = IGun.getIGunOrNull(gun);
        return iGun != null && attachmentId != null && AllowAttachmentTagMatcher.match(iGun.getGunId(gun), attachmentId);
    }

    public static boolean allowsAttachment(ItemStack gun, AttachmentType type, Identifier attachmentId) {
        return type != null && type != AttachmentType.NONE && allowsDirectAttachment(gun, attachmentId);
    }

    public static Identifier getSelectedAvailableSlotAdapter(ItemStack gun, AttachmentType type) {
        return null;
    }

    public static List<Map.Entry<Identifier, CommonSlotAdapterIndex>> getAvailableSlotAdapters(ItemStack gun,
                                                                                              AttachmentType type) {
        return List.of();
    }
}
