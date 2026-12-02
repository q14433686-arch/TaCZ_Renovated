package com.tacz.guns.api.item.gun;
public final class GunItemManager {
    public static AbstractGunItem gun;
    public static AbstractGunItem getGunItemRegistryObject(String type) { return "fixture:gun".equals(type) ? gun : null; }
}
