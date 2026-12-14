package com.tacz.guns.compat.shim.api.extension;

import net.minecraft.nbt.CompoundTag;

public interface IEntityPersistentData {
    default CompoundTag tacz$getPersistentData() {
        throw new RuntimeException();
    }
}