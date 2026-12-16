package com.tacz.guns.client.compat;

import com.tacz.guns.GunMod;
import com.tacz.guns.compat.rei.ReiPackRefresh;
import com.tacz.guns.resource.CommonAssetsManager;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;

/**
 * Rebuilds optional recipe-viewer registrations after TACZ's authoritative gun-pack cache arrives.
 *
 * <p>JEI and REI build TACZ categories and displays from the synchronized common indexes. A remote
 * gun-pack cache can arrive after the viewers' first registration pass, so registering categories
 * alone cannot make newly synced guns, workbenches, attachments, or ammo-query entries visible.
 * Requests are deliberately coalesced and deferred to {@link #tick(Minecraft)}: packet handling,
 * viewer internals, and client resources must all remain on the Minecraft client thread.</p>
 *
 * <p>REI replaces only our pack-owned displays after its reload barrier is idle; a synthetic
 * full REI plugin reload can discard server displays. For JEI, an optional NeoForge mixin captures
 * its lifecycle observer's resource-reload hook; newer versions may also expose
 * {@code mezz.jei.common.Internal#restartJei()}. If neither hook works, at most one normal client
 * resource reload is attempted per connection only when REI is absent. Neither path fakes a
 * recipe-sync event.</p>
 */
public final class RecipeViewerReloadBridge {
    // The observer is client-wide rather than connection-wide; keep it across clear().
    private static volatile ResourceManagerReloadListener jeiReloadListener;
    private static boolean reloadRequested;
    private static boolean reiPending;
    private static boolean reloadInProgress;
    private static boolean resourceFallbackUsed;

    private RecipeViewerReloadBridge() {
    }

    /** Captured by the optional NeoForge JEI mixin after the observer is constructed. */
    public static void setJeiReloadListener(ResourceManagerReloadListener listener) {
        jeiReloadListener = listener;
    }

    /** Queues one coalesced reload after cache installation and index rebuilding have completed. */
    public static void requestReload() {
        reloadRequested = hasJei();
        reiPending = hasRei();
    }

    /** Drops pending work when the client leaves before the synchronized cache can be used. */
    public static void clear() {
        reiPending = false;
        reloadRequested = false;
        reloadInProgress = false;
        resourceFallbackUsed = false;
    }

    /** Runs from {@code ClientTickEvent.Post} after the client has a level and player. */
    public static void tick(Minecraft client) {
        if (reloadInProgress || client.level == null || client.player == null) {
            return;
        }

        if (reiPending) {
            try {
                reiPending = !ReiPackRefresh.refreshWhenReady();
            } catch (RuntimeException | LinkageError ex) {
                reiPending = false;
                // Never use a destructive full reload as a fallback on an unfamiliar REI runtime.
                GunMod.LOGGER.warn("[TACZ Recipe Viewer] Could not refresh REI gun-pack entries; leaving server displays alone.", ex);
            }
        }
        if (!reloadRequested) return;
        reloadRequested = false;
        reloadInProgress = true;
        int tableCount = CommonAssetsManager.get().getAllBlocks().size();
        int recipeCount = CommonAssetsManager.get().getAllTableRecipes().size();
        GunMod.LOGGER.info("[TACZ Recipe Viewer] Refreshing after gun-pack sync ({} table(s), {} recipe(s)).",
                tableCount, recipeCount);

        // REI has its own pack-only refresh above. Restarting all its plugins here would discard
        // server-synchronized displays when JEI and REI are installed together.
        boolean requiresResourceFallback = !refreshJei(client);
        if (!requiresResourceFallback || resourceFallbackUsed) {
            reloadInProgress = false;
            if (requiresResourceFallback) {
                GunMod.LOGGER.warn("[TACZ Recipe Viewer] Lightweight refresh is unavailable; the one fallback for this connection was already used.");
            }
            return;
        }

        // A full resource reload can make REI rebuild plugins and discard server displays.
        // Leave JEI stale rather than use that fallback when both viewers are installed.
        if (hasRei()) {
            reloadInProgress = false;
            resourceFallbackUsed = true;
            GunMod.LOGGER.warn("[TACZ Recipe Viewer] JEI hook unavailable; skipping full resource reload while REI is installed. JEI entries may be stale.");
            return;
        }
        // An unrecognised viewer implementation gets exactly one resource-reload fallback per
        // connection. Resource reload does not enqueue this bridge, preventing a reload loop.
        resourceFallbackUsed = true;
        GunMod.LOGGER.warn("[TACZ Recipe Viewer] Viewer reload hook unavailable; falling back once to a client resource reload.");
        try {
            client.reloadResourcePacks().whenComplete((unused, throwable) -> client.execute(() -> {
                reloadInProgress = false;
                if (throwable == null) {
                    GunMod.LOGGER.warn("[TACZ Recipe Viewer] Client resource refresh completed, but this JEI version may still need a viewer restart.");
                } else {
                    GunMod.LOGGER.warn("[TACZ Recipe Viewer] Client resource refresh failed; recipe viewer data may be stale.",
                            throwable);
                }
            }));
        } catch (RuntimeException exception) {
            reloadInProgress = false;
            GunMod.LOGGER.warn("[TACZ Recipe Viewer] Could not start the client resource refresh.", exception);
        }
    }

    /**
     * Ask JEI's own NeoForge lifecycle observer to rebuild plugins without treating this as a
     * new recipe packet. Older 31.0.x builds do not expose Internal.restartJei(); the observer's
     * onResourceManagerReload hook is available there and only restarts an already-running JEI.
     * If the optional mixin cannot capture it, try the newer static entry point before the
     * connection-scoped resource reload fallback. Never fire a synthetic Fabric recipe event.
     */
    private static boolean refreshJei(Minecraft client) {
        ResourceManagerReloadListener listener = jeiReloadListener;
        if (listener != null) {
            try {
                listener.onResourceManagerReload(client.getResourceManager());
                return true;
            } catch (LinkageError | RuntimeException exception) {
                GunMod.LOGGER.debug("[TACZ Recipe Viewer] JEI lifecycle refresh unavailable.", exception);
            }
        }
        try {
            Class<?> internal = Class.forName("mezz.jei.common.Internal");
            Method restart = internal.getMethod("restartJei");
            restart.invoke(null);
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            GunMod.LOGGER.debug("[TACZ Recipe Viewer] JEI lightweight refresh unavailable.", exception);
            return false;
        }
    }

    private static boolean hasJei() {
        return ModList.get().isLoaded("jei");
    }

    private static boolean hasRei() {
        return ModList.get().isLoaded("roughlyenoughitems") || ModList.get().isLoaded("rei");
    }
}
