package com.tacz.guns.config.sync;
public class SyncConfig {
 public static final IntValue AMMO_BOX_STACK_SIZE = new IntValue();
 public static class IntValue { public int value=3; public int get() { return value; } }
}
