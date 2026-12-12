package net.minecraft.util;
public class Mth { public static float wrapDegrees(float x){float y=x%360;return y>=180?y-360:y< -180?y+360:y;} }
