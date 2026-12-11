package net.minecraft.client.renderer.texture;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
public final class TextureManager {
    public int registrations;
    private final Map<Identifier, AbstractTexture> textures = new HashMap<>();
    public void register(Identifier id, AbstractTexture texture) { registrations++; textures.put(id, texture); }
    public AbstractTexture getTexture(Identifier id) { return textures.get(id); }
    public void reset() { registrations = 0; textures.clear(); }
}
