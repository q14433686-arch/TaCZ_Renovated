package com.tacz.guns.api.event.common;
public class GunFirePostEvent {
    public Side getLogicalSide() { return new Side(); }
    public Object getShooter() { return null; }
    public Object getGunItemStack() { return null; }
    public static class Side { public boolean isClient() { return true; } }
}
