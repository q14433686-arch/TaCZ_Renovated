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
    // Append only: the 1.21.11 legacy codec writes enum ordinals. Ordinals after BLOCK_INDEX
    // are never shifted, so existing wire data stays decodable; needsExtendedSchema() then
    // classifies these new types as 1.2 extended-schema.
    ATTACHMENT_VARIANT_DATA, ATTACHMENT_VARIANT_INDEX,
    SLOT_ADAPTER_DATA, SLOT_ADAPTER_INDEX;

    public static final Codec<DataType> CODEC = Codec.STRING.xmap(DataType::valueOf, DataType::name);

    /** Types whose wire form needs the 1.2 extended chunk schema (index ordinals / object-form OEMs). */
    public boolean needsExtendedSchema() {
        return ordinal() > BLOCK_INDEX.ordinal();
    }
}
