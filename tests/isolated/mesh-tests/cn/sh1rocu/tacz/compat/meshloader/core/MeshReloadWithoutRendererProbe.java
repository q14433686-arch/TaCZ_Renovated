package cn.sh1rocu.tacz.compat.meshloader.core;

import cn.sh1rocu.tacz.compat.meshloader.TaczMeshyIntegration;
import net.minecraft.server.packs.resources.PreparableReloadListener;

import java.util.concurrent.CompletableFuture;

/** Run in a fresh JVM so a renderer initialization is observable independently of other tests. */
public final class MeshReloadWithoutRendererProbe {
    public static void main(String[] args) {
        if (System.getProperty("tacz.test.meshRendererInitialized") != null) throw new AssertionError("dirty JVM");
        PreparableReloadListener[] listener = new PreparableReloadListener[1];
        TaczMeshyIntegration.registerReloadListener((id, registered) -> listener[0] = registered);
        var barrier = new PreparableReloadListener.PreparationBarrier() {
            @Override public <T> CompletableFuture<T> wait(T value) { return CompletableFuture.completedFuture(value); }
        };
        listener[0].reload(null, Runnable::run, barrier, Runnable::run).join();
        if (System.getProperty("tacz.test.meshRendererInitialized") != null) {
            throw new AssertionError("reload initialized the GPU renderer");
        }
    }
}
