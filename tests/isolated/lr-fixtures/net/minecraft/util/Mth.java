package net.minecraft.util;
public final class Mth {
 public static final float DEG_TO_RAD=(float)Math.PI/180;
 public static double lerp(double delta,double start,double end){return start+delta*(end-start);}
 public static double clamp(double value,double min,double max){return Math.max(min,Math.min(max,value));}
}
