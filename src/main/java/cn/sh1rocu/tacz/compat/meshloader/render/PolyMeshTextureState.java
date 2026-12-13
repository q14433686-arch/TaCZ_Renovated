package cn.sh1rocu.tacz.compat.meshloader.render;

import net.minecraft.resources.Identifier;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Texture preloading bookkeeping, kept separate from the GPU renderer so an early resource reload
 * does not initialize its render pipelines. The touched set is used on the client/game thread;
 * failure logging retains the renderer's once-per-texture behavior across reloads.
 */
public final class PolyMeshTextureState {
    private static final Set<Identifier> TOUCHED_TEXTURES = new HashSet<>();
    private static final Set<Identifier> LOGGED_TEXTURE_FAILURES = ConcurrentHashMap.newKeySet();

    private PolyMeshTextureState() {}

    static boolean markTouched(Identifier texture) { return TOUCHED_TEXTURES.add(texture); }
    static void forgetTouch(Identifier texture) { TOUCHED_TEXTURES.remove(texture); }
    static boolean markFailure(Identifier texture) { return LOGGED_TEXTURE_FAILURES.add(texture); }

    /** Start a new reload generation without assuming vanilla released every texture. */
    public static void onResourceReload() { TOUCHED_TEXTURES.clear(); }
}
