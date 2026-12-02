package com.tacz.guns.config.sync;
public class SyncConfig { public static final Flag SERVER_SHOOT_COOLDOWN_V=new Flag(true), SERVER_SHOOT_NETWORK_V=new Flag(false);
 public static class Flag { public boolean value; Flag(boolean v){value=v;} public boolean get(){return value;} } }
