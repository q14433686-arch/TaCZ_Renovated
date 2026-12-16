package net.minecraft.client.model.geom.builders;
public record UVPair(float u, float v) {
    public static long pack(float u, float v) {
        return ((long) Float.floatToIntBits(u) & 0xffffffffL) << 32 | ((long) Float.floatToIntBits(v) & 0xffffffffL);
    }
    public static float unpackU(long uv) { return Float.intBitsToFloat((int) (uv >> 32)); }
    public static float unpackV(long uv) { return Float.intBitsToFloat((int) uv); }
}
