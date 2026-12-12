package net.minecraft.server.packs.resources;
import com.google.gson.JsonElement;
import net.minecraft.resources.Identifier;
import java.util.LinkedHashMap;
import java.util.Map;
/** Synthetic maps instead of filesystem, packs, overlays or the Minecraft resource manager. */
public final class ResourceManager {
    public final Map<Identifier, JsonElement> legacy = new LinkedHashMap<>();
    public final Map<Identifier, JsonElement> current = new LinkedHashMap<>();
}
