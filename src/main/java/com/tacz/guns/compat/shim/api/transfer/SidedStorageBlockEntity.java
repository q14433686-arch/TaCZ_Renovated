package com.tacz.guns.compat.shim.api.transfer;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jetbrains.annotations.Nullable;

/** 按面暴露物品能力的方块实体（26.2 用 {@code Capabilities.Item.BLOCK} 注册）。 */
public interface SidedStorageBlockEntity {
    @Nullable
    ResourceHandler<ItemResource> getItemHandler(@Nullable Direction side);
}
