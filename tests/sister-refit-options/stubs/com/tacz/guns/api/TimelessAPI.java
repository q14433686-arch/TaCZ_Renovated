package com.tacz.guns.api;

import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.index.CommonAttachmentVariantIndex;
import com.tacz.guns.resource.index.CommonSlotAdapterIndex;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Delegates to the in-memory provider instead of the real CommonAssetsManager; the signatures
 * and null handling are the production ones the option/selection code relies on.
 */
public final class TimelessAPI {
    private TimelessAPI() {
    }

    public static Optional<CommonAttachmentVariantIndex> getCommonAttachmentVariantIndex(Identifier id) {
        return Optional.ofNullable(CommonAssetsManager.get().getAttachmentVariantIndex(id));
    }

    public static Optional<CommonSlotAdapterIndex> getCommonSlotAdapterIndex(Identifier id) {
        return Optional.ofNullable(CommonAssetsManager.get().getSlotAdapterIndex(id));
    }

    public static Set<Map.Entry<Identifier, CommonAttachmentVariantIndex>> getAllCommonAttachmentVariantIndex() {
        return CommonAssetsManager.get().getAllAttachmentVariants();
    }

    public static Set<Map.Entry<Identifier, CommonSlotAdapterIndex>> getAllCommonSlotAdapterIndex() {
        return CommonAssetsManager.get().getAllSlotAdapters();
    }
}
