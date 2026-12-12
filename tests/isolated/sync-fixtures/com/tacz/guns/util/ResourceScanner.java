package com.tacz.guns.util;
import com.google.gson.JsonElement;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import java.util.Map;
public final class ResourceScanner {
    public static Map<Identifier, JsonElement> scanDirectory(ResourceManager resources, FileToIdConverter converter, Object gson) {
        return resources.legacy;
    }
}
