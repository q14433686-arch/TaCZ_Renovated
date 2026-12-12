package com.tacz.guns.init;

import com.tacz.guns.entity.sync.core.DataHolder;
import java.util.function.Supplier;

/** Attachment type substitute; not a NeoForge registry. */
public final class CapabilityRegistry {
    public static final Supplier<DataHolder> DATA_HOLDER = DataHolder::new;
}
