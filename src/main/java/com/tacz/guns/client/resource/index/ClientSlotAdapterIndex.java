package com.tacz.guns.client.resource.index;

import com.tacz.guns.client.model.BedrockAttachmentModel;
import com.tacz.guns.client.resource.ClientAssetsManager;
import com.tacz.guns.resource.pojo.SlotAdapterIndexPOJO;
import org.jetbrains.annotations.Nullable;

/** 1.2.0 变体·插槽簇：槽位适配器的客户端显示索引，对齐姊妹 ClientSlotAdapterIndex。 */
public final class ClientSlotAdapterIndex extends RefitOptionModel {
    public ClientSlotAdapterIndex(SlotAdapterIndexPOJO pojo) {
        super(pojo.getName(), ClientAssetsManager.INSTANCE.getSlotAdapterDisplay(pojo.getDisplay()));
    }

    public @Nullable BedrockAttachmentModel getAdapterModel() {
        return getModel();
    }
}