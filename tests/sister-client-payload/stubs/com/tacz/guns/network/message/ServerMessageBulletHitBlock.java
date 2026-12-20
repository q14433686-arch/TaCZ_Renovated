package com.tacz.guns.network.message;

public class ServerMessageBulletHitBlock {
    public static class Hit { public double x, y, z; }
    public Hit hit() { return new Hit(); }
    public Object face() { return null; }
    public Object block() { return null; }
    public String ammo() { return ""; }
    public String gun() { return ""; }
    public String display() { return ""; }
}
