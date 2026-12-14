package com.tacz.guns.compat.shim.util.itemhandler;

import net.minecraft.nbt.Tag;

public interface INBTSerializable<T extends Tag> {
    T serializeNBT();

    void deserializeNBT(T var1);
}
