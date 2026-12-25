package com.tacz.guns.client.network;

import com.tacz.guns.api.LogicalSide;
import com.tacz.guns.api.client.event.SwapItemWithOffHand;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.api.event.common.GunDrawEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.api.event.common.GunFinishReloadEvent;
import com.tacz.guns.api.event.common.GunFireSelectEvent;
import com.tacz.guns.api.event.common.GunMeleeEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.client.event.ClientGunTimeLifecycle;
import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
import com.tacz.guns.client.gui.GunRefitScreen;
import com.tacz.guns.client.gui.GunSmithTableScreen;
import com.tacz.guns.client.resource.ClientIndexManager;
import com.tacz.guns.client.sound.SoundPlayManager;
import com.tacz.guns.network.message.ClientMessageSyncBaseTimestamp;
import com.tacz.guns.network.message.ServerMessageCraft;
import com.tacz.guns.network.message.ServerMessageLevelUp;
import com.tacz.guns.network.message.ServerMessageBulletHitBlock;
import com.tacz.guns.network.message.ServerMessageGunUnload;
import com.tacz.guns.network.message.ServerMessageRefreshRefitScreen;
import com.tacz.guns.network.message.ServerMessageSound;
import com.tacz.guns.network.message.ServerMessageSwapItem;
import com.tacz.guns.network.message.ServerMessageSyncBaseTimestamp;
import com.tacz.guns.network.message.ServerMessageSyncGunPack;
import com.tacz.guns.network.message.ServerMessageSyncGunPackPart;
import com.tacz.guns.network.message.ServerMessageSyncGunPackPartV2;
import com.tacz.guns.network.message.ServerMessageUpdateEntityData;
import com.tacz.guns.particles.BulletHoleOption;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.network.message.event.ServerMessageGunActionPost;
import com.tacz.guns.network.message.event.ServerMessageGunDraw;
import com.tacz.guns.network.message.event.ServerMessageGunFire;
import com.tacz.guns.network.message.event.ServerMessageGunFireSelect;
import com.tacz.guns.network.message.event.ServerMessageGunHurt;
import com.tacz.guns.network.message.event.ServerMessageGunKill;
import com.tacz.guns.network.message.event.ServerMessageGunMelee;
import com.tacz.guns.network.message.event.ServerMessageGunReload;
import com.tacz.guns.network.message.event.ServerMessageGunShoot;
import com.tacz.guns.resource.network.CommonNetworkCache;
import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.network.GunPackSync;
import com.tacz.guns.resource.network.GunPackSyncCodec;
import com.tacz.guns.resource.network.GunPackSyncSchema;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.SessionSearchTrees;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.CreativeModeTabSearchRegistry;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public final class ClientPacketHandlers {
    private ClientPacketHandlers() {
    }

    private static LivingEntity living(int id) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return null;
        }
        Entity entity = level.getEntity(id);
        return entity instanceof LivingEntity living ? living : null;
    }

    public static void onBulletHitBlock(ServerMessageBulletHitBlock packet, boolean incendiary) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || packet == null || packet.hit() == null
                || !Double.isFinite(packet.hit().x) || !Double.isFinite(packet.hit().y) || !Double.isFinite(packet.hit().z)) {
            return;
        }
        minecraft.particleEngine.createParticle(
                new BulletHoleOption(packet.face(), packet.block(), packet.ammo(), packet.gun(), packet.display(), incendiary),
                packet.hit().x, packet.hit().y, packet.hit().z, 0, 0, 0);
    }

    public static void onGunFire(ServerMessageGunFire message) {
        LivingEntity living = living(message.shooterId);
        if (living != null) {
            NeoForge.EVENT_BUS.post(new GunFireEvent(living, message.gunItemStack, LogicalSide.CLIENT));
        }
    }

    /**
     * 远程玩家的击发后/换弹完成观察事件。本地玩家自己不走这条包（FIRE 由
     * LocalPlayerShoot 在本地直接发布 GunFirePostEvent；FINISH_RELOAD 会回送给自己一次）。
     * 远程的 GunFireEvent（击发前、可取消语义的观察）仍经 onGunFire 发布，不受影响。
     */
    public static void onGunActionPost(ServerMessageGunActionPost message) {
        if (Minecraft.getInstance().player == null) {
            return;
        }
        LivingEntity shooter = living(message.entityId());
        if (shooter == null) {
            return;
        }
        switch (message.kind()) {
            case FIRE -> NeoForge.EVENT_BUS.post(new GunFirePostEvent(shooter, message.stack(), LogicalSide.CLIENT));
            case FINISH_RELOAD -> NeoForge.EVENT_BUS.post(new GunFinishReloadEvent(shooter, message.stack(), LogicalSide.CLIENT));
        }
    }

    public static void onGunShoot(ServerMessageGunShoot message) {
        LivingEntity living = living(message.shooterId);
        if (living != null) {
            NeoForge.EVENT_BUS.post(new GunShootEvent(living, message.gunItemStack, LogicalSide.CLIENT));
        }
    }

    public static void onGunReload(ServerMessageGunReload message) {
        LivingEntity living = living(message.shooterId);
        if (living != null) {
            NeoForge.EVENT_BUS.post(new GunReloadEvent(living, message.gunItemStack, LogicalSide.CLIENT));
        }
    }

    public static void onGunDraw(ServerMessageGunDraw message) {
        LivingEntity living = living(message.entityId);
        if (living != null) {
            NeoForge.EVENT_BUS.post(new GunDrawEvent(living, message.previousGunItem, message.currentGunItem, LogicalSide.CLIENT));
        }
    }

    public static void onGunFireSelect(ServerMessageGunFireSelect message) {
        LivingEntity living = living(message.shooterId);
        if (living != null) {
            NeoForge.EVENT_BUS.post(new GunFireSelectEvent(living, message.gunItemStack, LogicalSide.CLIENT));
        }
    }

    public static void onGunMelee(ServerMessageGunMelee message) {
        LivingEntity living = living(message.shooterId);
        if (living != null) {
            NeoForge.EVENT_BUS.post(new GunMeleeEvent(living, message.gunItemStack, LogicalSide.CLIENT));
        }
    }

    public static void onGunHurt(ServerMessageGunHurt message) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        Entity bullet = level.getEntity(message.bulletId);
        Entity hurtEntity = level.getEntity(message.hurtEntityId);
        LivingEntity attacker = level.getEntity(message.attackerId) instanceof LivingEntity living ? living : null;
        NeoForge.EVENT_BUS.post(new EntityHurtByGunEvent.Post(
                bullet, hurtEntity, attacker,
                message.getGunId(), message.getGunDisplayId(), message.getAmount(), null,
                message.isHeadShot(), message.getHeadshotMultiplier(), LogicalSide.CLIENT
        ));
    }

    public static void onGunKill(ServerMessageGunKill message) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        Entity bullet = level.getEntity(message.bulletId);
        LivingEntity killedEntity = level.getEntity(message.killEntityId) instanceof LivingEntity living ? living : null;
        LivingEntity attacker = level.getEntity(message.attackerId) instanceof LivingEntity living ? living : null;
        NeoForge.EVENT_BUS.post(new EntityKillByGunEvent(
                bullet, killedEntity, attacker,
                message.getGunId(), message.getGunDisplayId(), message.getBaseDamage(), null,
                message.isHeadShot(), message.getHeadshotMultiplier(), LogicalSide.CLIENT
        ));
    }

    public static void onSound(ServerMessageSound message) {
        SoundPlayManager.playMessageSound(message);
    }

    public static void onGunUnload(ServerMessageGunUnload message, ICommonPacketListener listener) {
        if (!isCurrentPlayListener(listener)) {
            return;
        }
        var player = Minecraft.getInstance().player;
        if (player != null) {
            SoundPlayManager.playUnloadSound(player, message.gunId, message.gunDisplayId);
        }
    }

    public static void onCraft(ServerMessageCraft message) {
        if (Minecraft.getInstance().gui.screen() instanceof GunSmithTableScreen screen) {
            screen.updateIngredientCount();
        }
    }

    public static void onRefreshRefit(ServerMessageRefreshRefitScreen message) {
        // The server has just synchronized the modified gun stack. Rebuild the local
        // AttachmentCacheProperty as well; ADS, recoil, RPM, weight and silence consumers
        // read this cache rather than recalculating directly from the inventory every tick.
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && IGun.getIGunOrNull(minecraft.player.getMainHandItem()) != null) {
            AttachmentPropertyManager.postChangeEvent(minecraft.player, minecraft.player.getMainHandItem());
        }
        GunRefitScreen.refresh();
    }

    public static void onSwapItem(ServerMessageSwapItem message) {
        NeoForge.EVENT_BUS.post(new SwapItemWithOffHand());
    }

    public static void onLevelUp(ServerMessageLevelUp message) {
        // Intentional no-op: the current TaCZ 1.1.8 API has no level/experience manager,
        // no server sender, and AbstractGunItem reports max level zero. Do not fabricate
        // a client-side progression or toast for this reserved compatibility payload.
    }

    public static void onUpdateEntityData(ServerMessageUpdateEntityData message) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        Entity entity = level.getEntity(message.entityId);
        if (entity == null) {
            return;
        }
        var syncedData = com.tacz.guns.entity.sync.core.SyncedEntityData.instance();
        message.getEntries().forEach(entry -> syncedData.set(entity, entry.getKey(), entry.getValue()));
    }

    private static final GunPackSync.Receiver GUN_PACK_RECEIVER = new GunPackSync.Receiver();
    // A v2 transfer must never be stitched onto v1 bytes: the schemas differ.
    private static final GunPackSync.Receiver GUN_PACK_RECEIVER_V2 = new GunPackSync.Receiver();
    private static ICommonPacketListener gunPackListener;

    private static boolean isCurrentPlayListener(ICommonPacketListener listener) {
        Minecraft client = Minecraft.getInstance();
        // Minecraft.getConnection() becomes the new play listener during handleLogin,
        // before its following pack/timestamp packets, even before the next client tick.
        // Reconfiguration reuses the Connection but constructs a different listener.
        Connection connection = listener == null ? null : listener.getConnection();
        return ClientPacketSession.accepts(client.getConnection(), listener,
                connection != null && connection.isConnected(), ClientGunTimeLifecycle.isWorldEnding(client));
    }

    public static void clearPendingGunPackSync() {
        GUN_PACK_RECEIVER.clear();
        GUN_PACK_RECEIVER_V2.clear();
        gunPackListener = null;
    }

    /**
     * Compatibility entry point for direct callers compiled against the old connection-only
     * signature. A socket can be reused after reconfiguration, so it cannot prove which play
     * listener originated a queued packet. New packet handlers must capture and pass the listener.
     * Call on the client thread and only for data known to belong to the current play session.
     */
    @Deprecated
    public static void onSyncGunPackPart(ServerMessageSyncGunPackPart message, Connection connection) {
        var current = Minecraft.getInstance().getConnection();
        if (current != null && current.getConnection() == connection) {
            onSyncGunPackPart(message, (ICommonPacketListener) current);
        }
    }

    public static void onSyncGunPackPart(ServerMessageSyncGunPackPart message, ICommonPacketListener listener) {
        if (!isCurrentPlayListener(listener)) return;
        if (gunPackListener != listener) {
            clearPendingGunPackSync();
            gunPackListener = listener;
        }
        try {
            byte[] complete = GUN_PACK_RECEIVER.accept(message.part());
            if (complete == null) return;
            // Finish decoding and installation on the packet's main-thread queue before
            // the subsequent vanilla / NeoForge recipe packets reach JEI or REI.
            onSyncGunPack(new ServerMessageSyncGunPack(GunPackSyncCodec.decode(complete)), listener);
        } catch (IOException | RuntimeException e) {
            clearPendingGunPackSync();
            com.tacz.guns.GunMod.LOGGER.error("Failed to synchronize gun-pack data", e);
            listener.disconnect(Component.literal("Failed to synchronize gun-pack data"));
        }
    }

    /**
     * Compatibility signature for synchronous current-session callers; it cannot distinguish
     * old and new listeners that reuse a socket. Packet handlers must use the listener overload.
     */
    @Deprecated
    public static void onSyncGunPack(ServerMessageSyncGunPack message, Connection connection) {
        var current = Minecraft.getInstance().getConnection();
        if (current != null && current.getConnection() == connection) {
            onSyncGunPack(message, (ICommonPacketListener) current);
        }
    }

    /** v2: the negotiated channel that may also carry variants and slot adapters. */
    @Deprecated
    public static void onSyncGunPackPartV2(ServerMessageSyncGunPackPartV2 message, Connection connection) {
        var current = Minecraft.getInstance().getConnection();
        if (current != null && current.getConnection() == connection) {
            onSyncGunPackPartV2(message, (ICommonPacketListener) current);
        }
    }

    public static void onSyncGunPackPartV2(ServerMessageSyncGunPackPartV2 message, ICommonPacketListener listener) {
        if (!isCurrentPlayListener(listener)) return;
        if (gunPackListener != listener) {
            clearPendingGunPackSync();
            gunPackListener = listener;
        }
        try {
            byte[] complete = GUN_PACK_RECEIVER_V2.accept(message.part());
            if (complete == null) return;
            installGunPack(GunPackSyncCodec.decode(complete), listener, true);
        } catch (IOException | RuntimeException e) {
            clearPendingGunPackSync();
            com.tacz.guns.GunMod.LOGGER.error("Failed to synchronize extended gun-pack data", e);
            listener.disconnect(Component.literal("Failed to synchronize gun-pack data"));
        }
    }

    public static void onSyncGunPack(ServerMessageSyncGunPack message, ICommonPacketListener listener) {
        if (!isCurrentPlayListener(listener)) return;
        clearPendingGunPackSync();
        // Both established and chunked v1 channels have the old attachment semantics.
        // A different server must not bypass the sender-side gate and silently install
        // 1.2 OEM data before the corresponding consumers and protocol are negotiated.
        if (!GunPackSyncSchema.supportsV1(message.getCache())) {
            listener.disconnect(Component.literal("This server sent an unsupported gun-pack attachment schema."));
            return;
        }
        installGunPack(message.getCache(), listener, false);
    }

    /**
     * Applies an already-gated cache. {@code extended} records which channel delivered it, so a
     * v1 payload can never install variant/adapter resources even if one were smuggled in.
     */
    private static void installGunPack(Map<DataType, Map<Identifier, String>> cache,
                                       ICommonPacketListener listener, boolean extended) {
        if (extended) {
            if (!GunPackSyncSchema.supportsV2(cache)) {
                listener.disconnect(Component.literal("This server sent an unsupported extended gun-pack schema."));
                return;
            }
        }
        CommonNetworkCache.INSTANCE.fromNetwork(cache);
        ClientIndexManager.reload();

        // OnDatapackSyncEvent sends this cache before the vanilla recipe update and the
        // requested NeoForge recipe-content payload. Those native packets trigger REI's
        // reload and JEI's startup/restart respectively, after the indexes above are ready.
        // Do not invoke REI's internal reload hook here: it races the normal REI reload.

        // Creative tab contents are built before the integrated server sends the gun-pack cache.
        // Rebuild them now so the tab receives initialized gun/ammo/attachment/workbench stacks
        // instead of the bare registry items that have no data-pack id or dynamic model.
        refreshCreativeTabContents();
    }

    /** Rebuild creative tabs and search indexes after TaCZ or LR installs its own pack data. */
    public static void refreshCreativeTabContents() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener connection = minecraft.getConnection();
        if (minecraft.level != null && connection != null && minecraft.player != null) {
            // 26.2: the creative tab screen derives this gate from
            // Player#canUseGameMasterBlocks() && Options#operatorItemsTab(). isCreative() is not the
            // same predicate any more (since 1.21.11 canUseGameMasterBlocks reads the permission
            // set, not Abilities#instabuild), so mirroring the screen keeps the contents built here
            // byte-identical to the ones the screen would build: the operator tab is neither served
            // to a creative-but-not-op player nor stripped from an op player.
            boolean hasPermissions =
                    minecraft.player.canUseGameMasterBlocks() && minecraft.options.operatorItemsTab().get();
            // tryRebuildTabContents intentionally skips identical feature/permission inputs.
            // Flip once to invalidate the pre-sync build, then rebuild with the real permission
            // state so vanilla operator-only tabs are not left in the temporary state. The second
            // pass is also what makes the search tab see the gun-pack stacks: it aggregates the
            // other tabs' search stacks, so it needs one full pass after those tabs were filled.
            CreativeModeTabs.tryRebuildTabContents(
                    connection.enabledFeatures(), !hasPermissions, minecraft.level.registryAccess());
            CreativeModeTabs.tryRebuildTabContents(
                    connection.enabledFeatures(), hasPermissions, minecraft.level.registryAccess());
            refreshCreativeSearchTrees(connection, minecraft.level);
        }
    }

    /**
     * Re-indexes the creative search trees from the tab contents that were just rebuilt.
     *
     * <p>Rebuilding the tab display lists is not enough to make the stacks searchable. The creative
     * search bar queries the asynchronous trees owned by {@link SessionSearchTrees}, and vanilla
     * only feeds them from {@code CreativeModeInventoryScreen#tryRebuildTabContents} -- a method that
     * returns before its indexing step whenever {@code CreativeModeTabs.tryRebuildTabContents}
     * reports "parameters unchanged". The two rebuild calls above leave the memoized parameters
     * equal to the ones the screen presents on its next open, so the screen short-circuits, the
     * trees keep their initial {@code SearchTree.empty()} value and every keyword silently matches
     * nothing (guns, ammo, attachments, workbench and the LRTactical tab alike).
     *
     * <p>This mirrors the indexing loop NeoForge 26.2 puts in that screen method: every tab with a
     * search bar is indexed under its own key, and the global search tab maps to
     * {@link SessionSearchTrees#CREATIVE_NAMES} / {@link SessionSearchTrees#CREATIVE_TAGS}. Running
     * it here is what the screen would have run, so it is also harmless in the cases where vanilla
     * does rebuild and re-index on its own.
     *
     * <p>Runs on the client main thread (the payload handler enqueues work), which is the thread
     * vanilla indexes from; the tree build itself is dispatched to the background executor by
     * {@code SessionSearchTrees}.
     */
    private static void refreshCreativeSearchTrees(ClientPacketListener connection, ClientLevel level) {
        SessionSearchTrees searchTrees = connection.searchTrees;
        HolderLookup.Provider holders = level.registryAccess();
        CreativeModeTabs.allTabs().stream().filter(CreativeModeTab::hasSearchBar).forEach(tab -> {
            List<ItemStack> stacks = List.copyOf(tab.getDisplayItems());
            searchTrees.updateCreativeTooltips(
                    holders, stacks, CreativeModeTabSearchRegistry.getNameSearchKey(tab));
            searchTrees.updateCreativeTags(stacks, CreativeModeTabSearchRegistry.getTagSearchKey(tab));
        });
    }

    /**
     * Compatibility signature for direct current-session calls on the client thread.
     * Context-free callers cannot authenticate queued work across a session change;
     * packet handlers must capture the originating listener and use the overload below.
     */
    @Deprecated
    public static void onSyncBaseTimestamp(ServerMessageSyncBaseTimestamp message) {
        onSyncBaseTimestamp(message, Minecraft.getInstance().getConnection());
    }

    /** A play-listener identity guards even when reconfiguration reuses the socket. */
    public static void onSyncBaseTimestamp(ServerMessageSyncBaseTimestamp message, ICommonPacketListener listener) {
        if (!isCurrentPlayListener(listener)) return;
        LocalPlayerDataHolder.clientBaseTimestamp = System.currentTimeMillis();
        // Notify the server to update its baseTimestamp too, preventing unbounded
        // timestamp drift between client and server that makes every shoot fail the
        // network timestamp check (alpha out of [-300, 300+2*tick]).
        ClientPacketDistributor.sendToServer(ClientMessageSyncBaseTimestamp.INSTANCE);
    }
}
