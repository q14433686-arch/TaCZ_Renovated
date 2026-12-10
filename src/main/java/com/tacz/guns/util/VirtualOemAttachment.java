package com.tacz.guns.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Marker used for pack-provided virtual parts, which must never be returned as physical items. */
public final class VirtualOemAttachment {
    private static final String VIRTUAL_OEM_TAG = "VirtualOemAttachment";

    private VirtualOemAttachment() { }

    /** Only pack-declared options may be installed without consuming a physical item. */
    public static boolean isAllowedVirtualOem(Identifier gunId, Identifier attachmentId, AttachmentType type) {
        if (gunId == null || attachmentId == null || type == null || type == AttachmentType.NONE) return false;
        return TimelessAPI.getCommonGunIndex(gunId).map(index -> {
            var option = index.getGunData().getBuiltInAttachmentOptions().get(type);
            return option != null && option.getAttachments().contains(attachmentId);
        }).orElse(false);
    }

    /**
     * 该配件 id 是否由枪包声明为「内置配件」。
     *
     * <p>内置件只存在于枪的数据里，永远不该作为实体物品被创建/掉落 ——
     * 提示框与改装界面据此把它记成虚拟件，而不是缺失的实体配件。</p>
     */
    public static boolean isBuiltinAttachment(Identifier attachmentId) {
        return TimelessAPI.getCommonAttachmentIndex(attachmentId)
                .map(index -> index.getPojo().isBuiltinAttachment())
                .orElse(false);
    }

    /** Visible refit choices exclude hidden defaults and the legacy empty-slot display. */
    public static boolean shouldShowIcon(Identifier gunId, Identifier attachmentId, AttachmentType type) {
        if (gunId == null || attachmentId == null || type == null || type == AttachmentType.NONE) return false;
        return TimelessAPI.getCommonGunIndex(gunId).map(index -> {
            var option = index.getGunData().getBuiltInAttachmentOptions().get(type);
            return option != null && option.isShowIcon() && option.getAttachments().contains(attachmentId)
                    && !attachmentId.equals(option.getDisplayAttachment());
        }).orElse(false);
    }

    public static void mark(ItemStack stack) {
        if (!stack.isEmpty()) {
            ItemNbtUtils.updateTag(stack, tag -> tag.putBoolean(VIRTUAL_OEM_TAG, true));
        }
    }

    public static boolean isMarked(ItemStack stack) {
        return !stack.isEmpty() && ItemNbtUtils.getTag(stack).getBooleanOr(VIRTUAL_OEM_TAG, false);
    }
}
