package com.tacz.guns.config.sync;
public final class SyncConfig {
    public static final Flag ENABLE_CRAWL = new Flag(), ENABLE_CRAWL_WITHOUT_GUN = new Flag();
    public static final class Flag { public boolean value; public boolean get() { return value; } }
}
