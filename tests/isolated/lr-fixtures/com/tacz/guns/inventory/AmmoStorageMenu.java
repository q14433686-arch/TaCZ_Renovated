package com.tacz.guns.inventory;

import java.util.List;

/** Records client menu snapshots, not inventory transfers or server validation. */
public final class AmmoStorageMenu {
    public final int containerId;
    public int updates;
    public int capacity;
    public long used;
    public List<AmmoStorageEntry> entries = List.of();
    public AmmoStorageMenu(int containerId) { this.containerId = containerId; }
    public void setContents(int capacity, long used, List<AmmoStorageEntry> entries) {
        updates++;
        this.capacity = capacity;
        this.used = used;
        this.entries = List.copyOf(entries);
    }
}
