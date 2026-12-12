package net.minecraft.resources;
public record FileToIdConverter(String directory) {
    public static FileToIdConverter json(String directory) { return new FileToIdConverter(directory); }
}
