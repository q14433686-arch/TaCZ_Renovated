package com.tacz.guns.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * 1.2.0 builtin/OEM 配件辅助：枪包 builtin_attachments 里声明的可安装 OEM 选项（虚拟配件）。
 * 与姊妹线 TaCZ_Refabricated_Unofficial 同名类逐字对齐（唯一适配：target 的 GunData getter 名为
 * getBuiltInAttachments()，姊妹为 getBuiltInAttachmentOptions()）。
 */
public final class VirtualOemAttachment {
    private static final String VIRTUAL_OEM_TAG = "VirtualOemAttachment";

    private VirtualOemAttachment() {
    }

    public static boolean isAllowedVirtualOem(Identifier gunId, Identifier attachmentId, AttachmentType type) {
        return TimelessAPI.getCommonGunIndex(gunId)
                .map(index -> {
                    var builtInAttachment = index.getGunData().getBuiltInAttachments().get(type);
                    return builtInAttachment != null && builtInAttachment.getAttachments().contains(attachmentId);
                })
                .orElse(false);
    }

    public static boolean shouldShowIcon(Identifier gunId, Identifier attachmentId, AttachmentType type) {
        return TimelessAPI.getCommonGunIndex(gunId)
                .map(index -> {
                    var builtInAttachment = index.getGunData().getBuiltInAttachments().get(type);
                    // 回退显示的配件已在枪上，不重复列入改装选项。
                    return builtInAttachment != null && builtInAttachment.getAttachments().contains(attachmentId)
                            && builtInAttachment.isShowIcon() && !attachmentId.equals(builtInAttachment.getDisplayAttachment());
                })
                .orElse(false);
    }

    public static boolean isBuiltinAttachment(Identifier attachmentId) {
        return TimelessAPI.getCommonAttachmentIndex(attachmentId)
                .map(index -> index.getPojo().isBuiltinAttachment())
                .orElse(false);
    }

    public static void mark(ItemStack attachmentStack) {
        ItemNbtUtils.updateTag(attachmentStack, tag -> tag.putBoolean(VIRTUAL_OEM_TAG, true));
    }

    public static boolean isMarked(ItemStack attachmentStack) {
        return !attachmentStack.isEmpty() && ItemNbtUtils.getTag(attachmentStack).getBooleanOr(VIRTUAL_OEM_TAG, false);
    }
}