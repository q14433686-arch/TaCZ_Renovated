package com.tacz.guns.network.message;

import com.tacz.guns.api.event.common.GunFinishReloadEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
import com.tacz.guns.client.network.ClientPacketHandlers;
import com.tacz.guns.network.message.event.ServerMessageGunActionPost;
import com.tacz.guns.client.resource.ClientIndexManager;
import com.tacz.guns.client.sound.SoundPlayManager;
import com.tacz.guns.resource.network.CommonNetworkCache;
import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.network.GunPackSync;
import com.tacz.guns.resource.network.GunPackSyncCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayDeque;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

/** Production payload handlers, reflection bridge, receiver and snapshot codec against game stubs. */
public final class ClientPayloadSessionTest {
    private static final class Context implements IPayloadContext {
        ICommonPacketListener listener;
        final Queue<Runnable> queue = new ArrayDeque<>();
        Context(ICommonPacketListener listener) { this.listener = listener; }
        @Override public ICommonPacketListener listener() { return listener; }
        @Override public CompletableFuture<Void> enqueueWork(Runnable work) {
            CompletableFuture<Void> result = new CompletableFuture<>();
            queue.add(() -> {
                try { work.run(); result.complete(null); }
                catch (Throwable failure) { result.completeExceptionally(failure); throw failure; }
            });
            return result;
        }
        void drain() { while (!queue.isEmpty()) queue.remove().run(); }
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static Map<DataType, Map<Identifier, String>> snapshot(String value) {
        // Values are valid v1 gun JSON; the long Base64 fixture remains incompressible.
        return Map.of(DataType.GUN_DATA, Map.of(Identifier.fromNamespaceAndPath("fixture", "gun"),
                "{\"fixture\":\"" + value + "\"}"));
    }
    private static Map<DataType, Map<Identifier, String>> unsupportedSnapshot() {
        return Map.of(DataType.GUN_DATA, Map.of(Identifier.fromNamespaceAndPath("fixture", "gun"),
                "{\"builtin_attachments\":{\"scope\":[\"fixture:scope\"]}}"));
    }
    private static void part(Context ctx, GunPackSync.Part part) {
        ServerMessageSyncGunPackPart.handle(new ServerMessageSyncGunPackPart(part), ctx);
    }
    private static void legacy(Context ctx, Map<DataType, Map<Identifier, String>> data) {
        ServerMessageSyncGunPack.handle(new ServerMessageSyncGunPack(data), ctx);
    }
    private static void syncTime(Context ctx) {
        ServerMessageSyncBaseTimestamp.handle(ServerMessageSyncBaseTimestamp.INSTANCE, ctx);
    }
    private static void unloadSound(Context ctx) {
        ServerMessageGunUnload.handle(new ServerMessageGunUnload(
                Identifier.fromNamespaceAndPath("fixture", "gun"), Identifier.fromNamespaceAndPath("fixture", "display")), ctx);
    }
    @SuppressWarnings("deprecation")
    public static void main(String[] args) throws Exception {
        byte[] entropy = new byte[400_000];
        new Random(5).nextBytes(entropy);
        var oldData = snapshot(Base64.getEncoder().encodeToString(entropy));
        var newData = snapshot("new-" + Base64.getEncoder().encodeToString(entropy));
        List<GunPackSync.Part> oldParts = GunPackSync.compressAndSplit(GunPackSyncCodec.encode(oldData));
        List<GunPackSync.Part> newParts = GunPackSync.compressAndSplit(GunPackSyncCodec.encode(newData));
        check(oldParts.size() > 1 && newParts.size() > 1, "fixture actually spans multiple chunks");

        Minecraft mc = Minecraft.getInstance();
        Connection socket = new Connection();
        ClientPacketListener oldPlay = new ClientPacketListener(socket);
        ClientPacketListener newPlay = new ClientPacketListener(socket);
        mc.level = new ClientLevel(); mc.player = new LocalPlayer(oldPlay);
        Context old = new Context(oldPlay);
        Context fresh = new Context(newPlay);
        part(old, oldParts.getFirst()); old.drain();
        check(ClientIndexManager.reloads == 0, "partial old transfer is not installed");

        mc.ending = true; // nested runTick, old player/connection still installed
        legacy(old, snapshot("stale")); syncTime(old); part(old, oldParts.get(1)); unloadSound(old); old.drain();
        check(ClientIndexManager.reloads == 0 && ClientPacketDistributor.SENT.isEmpty()
                        && LocalPlayerDataHolder.clientBaseTimestamp == -1 && SoundPlayManager.unloads == 0,
                "old callbacks and unload confirmation are rejected during teardown");
        // Deliberately leave the old receiver pending here: even if lifecycle cleanup
        // were missed, the next listener must not inherit its partially assembled data.
        CommonNetworkCache.INSTANCE.clear();
        mc.player = null; mc.level = null;
        legacy(old, snapshot("late")); syncTime(old); part(old, oldParts.get(1)); unloadSound(old);
        // A play-to-configuration transition keeps the same underlying socket, but its
        // next login installs a different listener and player before the next tick.
        mc.player = new LocalPlayer(newPlay); mc.level = new ClientLevel(); mc.ending = false;
        part(fresh, newParts.getFirst()); fresh.drain();
        old.listener = newPlay; // prove the payload listener was captured when received
        old.drain();
        for (int i = 1; i < newParts.size(); i++) part(fresh, newParts.get(i));
        fresh.drain();
        check(socket.isConnected() && ClientIndexManager.reloads == 1
                        && CommonNetworkCache.INSTANCE.cache.equals(newData),
                "new multipart transfer completes; old queued packets cannot replace it on reused socket");
        check(ClientPacketDistributor.SENT.isEmpty() && LocalPlayerDataHolder.clientBaseTimestamp == -1
                        && SoundPlayManager.unloads == 0,
                "old base-time and unload packets never affect the new session");
        unloadSound(fresh); fresh.drain();
        check(SoundPlayManager.unloads == 1, "current listener plays confirmed unload sound exactly once");
        var updated = snapshot("live");
        legacy(fresh, updated); syncTime(fresh); fresh.drain();
        check(ClientIndexManager.reloads == 2 && CommonNetworkCache.INSTANCE.cache.equals(updated)
                        && LocalPlayerDataHolder.clientBaseTimestamp > 0 && ClientPacketDistributor.SENT.size() == 1,
                "new legacy snapshot and timestamp accepted before first tick");

        // Public pre-port signatures remain binary callable for synchronous current-session
        // users. A context-free call cannot authenticate old work on a reused socket; the
        // production packet entry points above must use listener identities instead.
        ClientPacketHandlers.onSyncGunPack(new ServerMessageSyncGunPack(snapshot("wrong")), new Connection());
        check(ClientIndexManager.reloads == 2 && CommonNetworkCache.INSTANCE.cache.equals(updated),
                "legacy connection overload rejects a different socket");
        ClientPacketHandlers.onSyncGunPack(new ServerMessageSyncGunPack(snapshot("compat")), socket);
        ClientPacketHandlers.onSyncBaseTimestamp(ServerMessageSyncBaseTimestamp.INSTANCE);
        check(ClientIndexManager.reloads == 3 && CommonNetworkCache.INSTANCE.cache.equals(snapshot("compat"))
                        && ClientPacketDistributor.SENT.size() == 2,
                "old public sync signatures still work synchronously for the current session");
        for (var piece : newParts) {
            ClientPacketHandlers.onSyncGunPackPart(new ServerMessageSyncGunPackPart(piece), socket);
        }
        check(ClientIndexManager.reloads == 4 && CommonNetworkCache.INSTANCE.cache.equals(newData),
                "old multipart signature remains callable for the current session");

        socket.connected = false;
        legacy(fresh, snapshot("closed")); syncTime(fresh); fresh.drain();
        check(CommonNetworkCache.INSTANCE.cache.equals(newData) && ClientPacketDistributor.SENT.size() == 2,
                "closed connection is rejected");

        Connection badSocket = new Connection();
        ClientPacketListener badPlay = new ClientPacketListener(badSocket);
        mc.player = new LocalPlayer(badPlay);
        Context malformed = new Context(badPlay);
        part(malformed, newParts.get(1)); // no first part for this listener
        malformed.drain();
        check(!badSocket.isConnected() && ClientIndexManager.reloads == 4
                        && CommonNetworkCache.INSTANCE.cache.equals(newData),
                "out-of-order active transfer disconnects only its owner without installing data");
        Connection recoverySocket = new Connection();
        ClientPacketListener recoveryPlay = new ClientPacketListener(recoverySocket);
        mc.player = new LocalPlayer(recoveryPlay);
        Context recovery = new Context(recoveryPlay);
        for (var piece : newParts) part(recovery, piece);
        recovery.drain();
        check(recoverySocket.isConnected() && ClientIndexManager.reloads == 5
                        && CommonNetworkCache.INSTANCE.cache.equals(newData),
                "receiver clears failure state for the next session");
        Connection staleSocket = new Connection();
        Context staleUnsupported = new Context(new ClientPacketListener(staleSocket));
        legacy(staleUnsupported, unsupportedSnapshot());
        staleUnsupported.drain();
        check(staleSocket.isConnected() && recoverySocket.isConnected() && ClientIndexManager.reloads == 5
                        && CommonNetworkCache.INSTANCE.cache.equals(newData),
                "a stale listener cannot disconnect either session or install unsupported data");

        Connection unsupportedLegacySocket = new Connection();
        ClientPacketListener unsupportedLegacyPlay = new ClientPacketListener(unsupportedLegacySocket);
        mc.player = new LocalPlayer(unsupportedLegacyPlay);
        Context unsupportedLegacy = new Context(unsupportedLegacyPlay);
        legacy(unsupportedLegacy, unsupportedSnapshot());
        unsupportedLegacy.drain();
        check(!unsupportedLegacySocket.isConnected() && ClientIndexManager.reloads == 5
                        && CommonNetworkCache.INSTANCE.cache.equals(newData),
                "legacy v1 payload refuses unsupported OEM data before touching the existing cache");

        Connection unsupportedChunkSocket = new Connection();
        ClientPacketListener unsupportedChunkPlay = new ClientPacketListener(unsupportedChunkSocket);
        mc.player = new LocalPlayer(unsupportedChunkPlay);
        Context unsupportedChunk = new Context(unsupportedChunkPlay);
        for (var piece : GunPackSync.compressAndSplit(GunPackSyncCodec.encode(unsupportedSnapshot()))) part(unsupportedChunk, piece);
        unsupportedChunk.drain();
        check(!unsupportedChunkSocket.isConnected() && ClientIndexManager.reloads == 5
                        && CommonNetworkCache.INSTANCE.cache.equals(newData),
                "chunked v1 payload also refuses unsupported OEM data without installing it");

        Connection compatibleSocket = new Connection();
        ClientPacketListener compatiblePlay = new ClientPacketListener(compatibleSocket);
        mc.player = new LocalPlayer(compatiblePlay);
        Context compatible = new Context(compatiblePlay);
        var compatibleData = Map.of(DataType.GUN_DATA, Map.of(Identifier.fromNamespaceAndPath("fixture", "gun"),
                "{\"builtin_attachments\":{\"scope\":\"fixture:scope\"}}"));
        legacy(compatible, compatibleData);
        compatible.drain();
        check(compatibleSocket.isConnected() && ClientIndexManager.reloads == 6
                        && CommonNetworkCache.INSTANCE.cache.equals(compatibleData),
                "a fresh connection still accepts the legacy string representation");

        // 1.2.0 post-action dispatch: FIRE posts GunFirePostEvent, FINISH_RELOAD posts
        // GunFinishReloadEvent, and an unknown entity posts nothing.
        mc.level.entities.put(42, new LivingEntity());
        NeoForge.EVENT_BUS.posted.clear();
        ItemStack gunStack = new ItemStack(new Object());
        ClientPacketHandlers.onGunActionPost(new ServerMessageGunActionPost(ServerMessageGunActionPost.Kind.FIRE, 42, gunStack));
        ClientPacketHandlers.onGunActionPost(new ServerMessageGunActionPost(ServerMessageGunActionPost.Kind.FINISH_RELOAD, 42, gunStack));
        ClientPacketHandlers.onGunActionPost(new ServerMessageGunActionPost(ServerMessageGunActionPost.Kind.FIRE, 99, gunStack));
        check(NeoForge.EVENT_BUS.posted.size() == 2
                        && NeoForge.EVENT_BUS.posted.get(0) instanceof GunFirePostEvent
                        && NeoForge.EVENT_BUS.posted.get(1) instanceof GunFinishReloadEvent,
                "post-action payload dispatches fire/finish events only for known shooters");
        System.out.println("Production payload, sync receiver, schema rejection and reconfiguration-session tests passed against stubs");
    }
}
