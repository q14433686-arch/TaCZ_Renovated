package me.xjqsh.lrtactical.network;
public final class LrClientBridge {
 public static int invocations;
 public static void invoke(String method,Class<?>[] types,Object... arguments){invocations++;}
}
