package com.mojang.blaze3d.platform;
import java.util.HashSet;
import java.util.Set;
public class InputConstants {
 public static final int RELEASE = 0, PRESS = 1;
 public static final int KEY_LALT = 342, KEY_RALT = 346, KEY_R = 82;
 public static final Set<Integer> HELD = new HashSet<>();
 public enum Type { KEYSYM, MOUSE; public Key getOrCreate(int value){ return new Key(value, this); } }
 public static final Key UNKNOWN = new Key(-1, Type.KEYSYM);
 public record Key(int value, Type type) { public int getValue(){return value;} }
 public static boolean isKeyDown(Object window, int key){ return HELD.contains(key); }
}
