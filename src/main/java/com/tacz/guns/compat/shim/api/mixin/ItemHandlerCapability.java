package com.tacz.guns.compat.shim.api.mixin;

import com.tacz.guns.compat.shim.util.forge.LazyOptional;
import com.tacz.guns.compat.shim.util.itemhandler.IItemHandler;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

public interface ItemHandlerCapability {

    default LazyOptional<IItemHandler> tacz$getItemHandler(@Nullable Direction facing) {
        return LazyOptional.empty();
    }

    default void tacz$invalidateItemHandler() {
    }

    default void tacz$reviveItemHandler() {
    }
}