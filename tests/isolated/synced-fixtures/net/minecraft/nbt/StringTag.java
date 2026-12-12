package net.minecraft.nbt;
public record StringTag(String value) implements Tag {
    public static StringTag valueOf(String value) { return new StringTag(value); }
}
