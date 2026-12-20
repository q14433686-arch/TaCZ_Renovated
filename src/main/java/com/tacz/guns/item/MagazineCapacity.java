package com.tacz.guns.item;

/** Arithmetic for a magazine that may temporarily contain more than its current capacity. */
final class MagazineCapacity {
    private MagazineCapacity() {}

    static int available(int capacity, int loaded) {
        return Math.max(0, Math.max(0, capacity) - Math.max(0, loaded));
    }

    static int accepted(int capacity, int loaded, int offered) {
        return Math.min(Math.max(0, offered), available(capacity, loaded));
    }
}
