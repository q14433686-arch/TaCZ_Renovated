package net.minecraft.nbt;
public record IntTag(int value) implements Tag {
    public static IntTag valueOf(int value) { return new IntTag(value); }
    public int intValue() { return value; }
}
