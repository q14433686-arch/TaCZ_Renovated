package com.tacz.guns.entity.sync.core;
/** Storage substitute for provider identity tests; no real synced values. */
public final class DataHolder {
    final DataHolderCapabilityProvider provider = new DataHolderCapabilityProvider(this);
}
