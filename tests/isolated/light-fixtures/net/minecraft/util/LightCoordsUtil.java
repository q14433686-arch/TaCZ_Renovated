package net.minecraft.util;
public final class LightCoordsUtil {
 public static final int FULL_BRIGHT=0xF000F0;
 public static int pack(int block,int sky){return block<<4|sky<<20;} public static int block(int p){return p>>4&15;}
 public static int sky(int p){return p>>20&15;} public static int withBlock(int p,int block){return p&0xFF0000|block<<4;}
}
