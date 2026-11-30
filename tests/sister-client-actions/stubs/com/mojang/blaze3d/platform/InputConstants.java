package com.mojang.blaze3d.platform;
public class InputConstants {
 public enum Type { KEYSYM, MOUSE } public static final Key UNKNOWN=new Key(-1);
 public record Key(int value) { public int getValue(){return value;} }
}
