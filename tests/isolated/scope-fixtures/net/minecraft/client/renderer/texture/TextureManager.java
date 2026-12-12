package net.minecraft.client.renderer.texture;

import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;

/** Models register/replace/close and an eagerly initialized missing-texture lookup. */
public final class TextureManager {
    public int registrations;
    public int registrationAttempts;
    public boolean failBeforeRegistration;
    public boolean failAfterRegistration;
    private final Map<Identifier, AbstractTexture> textures = new HashMap<>();

    public void register(Identifier id, AbstractTexture texture) {
        registrationAttempts++;
        if (failBeforeRegistration) {
            failBeforeRegistration = false;
            throw new IllegalStateException("fixture registration failure before put");
        }
        AbstractTexture old = textures.put(id, texture);
        if (old != texture) {
            registrations++;
            if (old != null) {
                try { old.close(); } catch (Exception ignored) { /* MC safeClose also catches Exception */ }
            }
        }
        // An instrumented/third-party manager can throw after mutating the map.
        if (failAfterRegistration) {
            failAfterRegistration = false;
            throw new IllegalStateException("fixture registration failure after put");
        }
    }

    public AbstractTexture getTexture(Identifier id) {
        AbstractTexture texture = textures.get(id);
        if (texture != null) return texture;
        // The real manager loads/registers a SimpleTexture rather than returning null.
        texture = new MissingTexture();
        register(id, texture);
        return texture;
    }

    public void release(Identifier id) {
        AbstractTexture old = textures.remove(id);
        if (old != null) {
            try { old.close(); } catch (Exception ignored) {}
        }
    }

    public void reset() {
        textures.clear();
        registrations = registrationAttempts = 0;
        failBeforeRegistration = failAfterRegistration = false;
    }

    private static final class MissingTexture extends AbstractTexture {
        private MissingTexture() {
            texture = new GpuTexture();
            textureView = new GpuTextureView(texture);
        }
    }
}
