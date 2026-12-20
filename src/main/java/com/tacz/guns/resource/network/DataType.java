package com.tacz.guns.resource.network;

import com.mojang.serialization.Codec;

public enum DataType {
    /**
     * 需要同步到客户端的数据类型
     */
    GUN_DATA,
    ATTACHMENT_DATA,
    AMMO_INDEX,
    GUN_INDEX,
    ATTACHMENT_INDEX,
    RECIPES,
    RECIPE_FILTER,
    ATTACHMENT_TAGS,
    ALLOW_ATTACHMENT_TAGS,
    BLOCK_DATA,
    BLOCK_INDEX,
    // Append-only: the established legacy codec writes these names into NBT, but the v1
    // gate still refuses any non-empty extended map. Only the negotiated schema carries them.
    ATTACHMENT_VARIANT_DATA,
    ATTACHMENT_VARIANT_INDEX,
    SLOT_ADAPTER_DATA,
    SLOT_ADAPTER_INDEX;

    /** Data that a pre-1.2 client cannot represent, so v1 sync must never be offered it. */
    public boolean needsExtendedSchema() {
        return ordinal() > BLOCK_INDEX.ordinal();
    }

    public static final Codec<DataType> CODEC = Codec.STRING.xmap(DataType::valueOf, DataType::name);
}
