package net.minecraft.server.packs.resources;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Only the signature needed by the production listener; not the real reload engine. */
public interface PreparableReloadListener {
    CompletableFuture<Void> reload(SharedState state, Executor background, PreparationBarrier barrier, Executor game);
    final class SharedState {}
    interface PreparationBarrier { <T> CompletableFuture<T> wait(T value); }
}
