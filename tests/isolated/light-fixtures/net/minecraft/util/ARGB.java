package net.minecraft.util; public class ARGB { public static int multiply(int a,int b){int out=0;for(int s=0;s<32;s+=8)out|=((a>>>s&255)*(b>>>s&255)/255)<<s;return out;} }
