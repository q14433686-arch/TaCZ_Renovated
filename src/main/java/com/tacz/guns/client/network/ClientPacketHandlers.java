package com.tacz.guns.client.network;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.LogicalSide;
import com.tacz.guns.api.client.event.SwapItemWithOffHand;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.api.event.common.GunDrawEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunFireSelectEvent;
import com.tacz.guns.api.event.common.GunMeleeEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
import com.tacz.guns.client.gui.GunRefitScreen;
import com.tacz.guns.client.gui.GunSmithTableScreen;
import com.tacz.guns.client.resource.ClientIndexManager;
import com.tacz.guns.client.sound.SoundPlayManager;
import com.tacz.guns.util.time.GunTime;
import com.tacz.guns.network.message.ClientMessageSyncBaseTimestamp;
import com.tacz.guns.network.message.ServerMessageCraft;
import com.tacz.guns.network.message.ServerMessageLevelUp;
import com.tacz.guns.network.message.ServerMessageRefreshRefitScreen;
import com.tacz.guns.network.message.ServerMessageSound;
import com.tacz.guns.network.message.ServerMessageSwapItem;
import com.tacz.guns.network.message.ServerMessageSyncBaseTimestamp;
import com.tacz.guns.network.message.ServerMessageSyncGunPack;
import com.tacz.guns.network.message.ServerMessageUpdateEntityData;
import com.tacz.guns.network.message.ServerMessageAmmoStorageContents;
import com.tacz.guns.inventory.AmmoStorageMenu;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.network.message.event.ServerMessageGunDraw;
import com.tacz.guns.network.message.event.ServerMessageGunFire;
import com.tacz.guns.network.message.event.ServerMessageGunFireSelect;
import com.tacz.guns.network.message.event.ServerMessageGunHurt;
import com.tacz.guns.network.message.event.ServerMessageGunKill;
import com.tacz.guns.network.message.event.ServerMessageGunMelee;
import com.tacz.guns.network.message.event.ServerMessageGunReload;
import com.tacz.guns.network.message.event.ServerMessageGunShoot;
import com.tacz.guns.resource.network.CommonNetworkCache;
import com.tacz.guns.resource.network.GunPackSync;
import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.network.WorkbenchRecipeCounts;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.network.message.ServerMessageSyncGunPackPart;
import io.netty.buffer.Unpooled;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;
import java.util.Map;
import java.io.IOException;

public final class ClientPacketHandlers {
    private ClientPacketHandlers() {
    }

    /** Single in-flight gun pack snapshot; cleared on disconnect so partial data is discarded. */
    private static final GunPackSync.Receiver GUN_PACK_RECEIVER = new GunPackSync.Receiver();

    private static LivingEntity living(int id) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return null;
        }
        Entity entity = level.getEntity(id);
        return entity instanceof LivingEntity living ? living : null;
    }

    public static void onGunFire(ServerMessageGunFire message) {
        LivingEntity living = living(message.shooterId);
        if (living != null) {
            NeoForge.EVENT_BUS.post(new GunFireEvent(living, message.gunItemStack, LogicalSide.CLIENT));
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

    public static void onGunActionPost(com.tacz.guns.network.message.event.ServerMessageGunActionPost message) {
        LivingEntity living = living(message.entityId());
        if (living == null) {
            return;
        }
        switch (message.kind()) {
            case FIRE -> NeoForge.EVENT_BUS.post(new com.tacz.guns.api.event.common.GunFirePostEvent(living, message.stack(), LogicalSide.CLIENT));
            case FINISH_RELOAD -> NeoForge.EVENT_BUS.post(new com.tacz.guns.api.event.common.GunFinishReloadEvent(living, message.stack(), LogicalSide.CLIENT));
        }
    }

    /** 1.2.0：方块命中通知（弹孔/燃烧标记/贴花），取代 vanilla sendParticles 广播。 */
    public static void onBulletHitBlock(com.tacz.guns.network.message.ServerMessageBulletHitBlock packet, boolean incendiary) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || !Double.isFinite(packet.hit().x) || !Double.isFinite(packet.hit().y) || !Double.isFinite(packet.hit().z)) return;
        mc.particleEngine.createParticle(new com.tacz.guns.particles.BulletHoleOption(packet.face(), packet.block(),
                        packet.ammo(), packet.gun(), packet.display(), incendiary),
                packet.hit().x, packet.hit().y, packet.hit().z, 0, 0, 0);
    }

    /** 1.2.0：服务端枪包兼容性告警（仅显示名，仅当前连接）。 */
    public static void onPackWarnings(com.tacz.guns.network.message.ServerMessagePackWarnings message, Connection connection) {
        if (isCurrent(connection)) com.tacz.guns.client.event.PackCompatibilityNotice.accept(message.packs());
    }

    /** 1.2.0：远程动画粒子令牌投递。 */
    public static void onAnimationParticleDelivery(com.tacz.guns.network.message.AnimationParticleMessages.Delivery message) {
        com.tacz.guns.client.particle.RemoteAnimationParticles.accept(message);
    }

    public static void onGunUnload(com.tacz.guns.network.message.ServerMessageGunUnload message) {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            SoundPlayManager.playUnloadSound(player, message.gunId, message.gunDisplayId);
        }
    }

    public static void onCraft(ServerMessageCraft message) {
        if (Minecraft.getInstance().screen instanceof GunSmithTableScreen screen) {
            screen.updateIngredientCount();
        }
    }

    // 弹药库内容同步（S2C）。姊妹线经 ClientPlayNetworking.Context + @Environment(CLIENT)；
    // NeoForge 经 ClientPacketBridge 反射调用本方法，使 Minecraft 不进入公共代码常量池。
    // record 字段 private，经访问器 containerId()/capacityStacks()/usedStacks()/entries() 读取。
    public static void onAmmoStorageContents(ServerMessageAmmoStorageContents message) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.containerMenu instanceof AmmoStorageMenu menu
                && menu.containerId == message.containerId()) {
            menu.setContents(message.capacityStacks(), message.usedStacks(), message.entries());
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

    /** Discard partial data on disconnect; packet processing always runs on the client thread. */
    public static void clearPendingGunPackSync() {
        GUN_PACK_RECEIVER.clear();
    }

    private static boolean isCurrent(Connection connection) {
        var handler = Minecraft.getInstance().getConnection();
        return handler != null && handler.getConnection() == connection && connection.isConnected();
    }

    /** Legacy NeoForge channel: the connection is captured when the packet is received. */
    public static void onSyncGunPack(ServerMessageSyncGunPack message, Connection connection) {
        installGunPackCache(message.getCache(), connection);
    }

    /** Assemble and install the new chunk protocol only for the current connection. */
    public static void onSyncGunPackPart(ServerMessageSyncGunPackPart message, Connection connection) {
        if (!isCurrent(connection)) return;
        try {
            byte[] data = GUN_PACK_RECEIVER.accept(message.part());
            if (data == null) return;
            var buffer = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
            try {
                installGunPackCache(ServerMessageSyncGunPack.readCache(buffer, GunPackSync.MAX_SYNC_SIZE), connection);
            } finally {
                buffer.release();
            }
        } catch (IOException | RuntimeException exception) {
            GUN_PACK_RECEIVER.clear();
            GunMod.LOGGER.error("Failed to synchronize gun pack data", exception);
            connection.disconnect(Component.literal("Failed to synchronize gun pack data"));
        }
    }

    /** Install the network cache and rebuild the client indexes in order. */
    private static void installGunPackCache(Map<DataType, Map<Identifier, String>> cache, Connection sourceConnection) {
        if (!isCurrent(sourceConnection)) return;
        if (!sourceConnection.isMemoryConnection()) {
            CommonAssetsManager.clearInstance();
        }
        // Ordering is intentional: viewers must observe the newly installed cache and rebuilt index.
        CommonNetworkCache.INSTANCE.fromNetwork(cache);
        var wire = cache.getOrDefault(DataType.RECIPES, Map.of());
        GunMod.LOGGER.info("[TaCZ Workbench Sync] {} table recipes from server; tacz namespace: received {}, decoded {}; {} workbenches",
                wire.size(), WorkbenchRecipeCounts.inTaczNamespace(wire.keySet()),
                WorkbenchRecipeCounts.inTaczNamespace(CommonNetworkCache.INSTANCE.tableRecipe.keySet()), CommonNetworkCache.INSTANCE.getAllBlocks().size());
        ClientIndexManager.reload();

        // 1.2.0 批4：远程连接上枪包是同步来的，通知配方查看器（JEI/REI）在下一个 tick 刷新；集成服不需要。
        if (!sourceConnection.isMemoryConnection()) {
            com.tacz.guns.client.compat.RecipeViewerReloadBridge.requestReload();
        }

        refreshCreativeTabContents();
    }

    /** Rebuild creative tabs and search indexes after TaCZ installs its own pack data. */
    private static void refreshCreativeTabContents() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.getConnection() != null && minecraft.player != null) {
            // LocalPlayer does not expose the server permission level in 26.1.2.
            // Creative mode is the same gate used by the client tab screen for this local world;
            // the custom TaCZ tab itself does not depend on this flag.
            boolean hasPermissions = minecraft.player.isCreative();
            // tryRebuildTabContents intentionally skips identical feature/permission inputs.
            // Flip once to invalidate the pre-sync build, then rebuild with the real permission
            // state so vanilla operator-only tabs are not left in the temporary state.
            CreativeModeTabs.tryRebuildTabContents(
                    minecraft.getConnection().enabledFeatures(), !hasPermissions, minecraft.level.registryAccess());
            CreativeModeTabs.tryRebuildTabContents(
                    minecraft.getConnection().enabledFeatures(), hasPermissions, minecraft.level.registryAccess());
            // tryRebuildTabContents 只重建各标签页的展示列表，不重建创造模式搜索栏实际查询的
            // SessionSearchTrees 索引。原版 CreativeModeInventoryScreen 在重建标签的同时会调用
            // searchTrees#updateCreativeTooltips/updateCreativeTags；但本同步发生在屏幕打开之前，
            // 等屏幕打开时 tryRebuildTabContents 因参数未变而跳过，搜索树就停留在同步前的空索引上，
            // 表现为「创造模式搜索栏搜不到任何物品」。这里显式补一次搜索树重建。
            net.minecraft.client.multiplayer.SessionSearchTrees searchTrees = minecraft.getConnection().searchTrees();
            List<ItemStack> searchItems = List.copyOf(CreativeModeTabs.searchTab().getDisplayItems());
            searchTrees.updateCreativeTooltips(minecraft.level.registryAccess(), searchItems);
            searchTrees.updateCreativeTags(searchItems);
        }
    }

    public static void onSyncBaseTimestamp(ServerMessageSyncBaseTimestamp message) {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            IClientPlayerGunOperator.fromLocalPlayer(player).getDataHolder().clientBaseTimestamp = GunTime.nowMillis();
        }
        // Notify the server to update its baseTimestamp too, preventing unbounded
        // timestamp drift between client and server that makes every shoot fail the
        // network timestamp check (alpha out of [-300, 300+2*tick]).
        ClientPacketDistributor.sendToServer(ClientMessageSyncBaseTimestamp.INSTANCE);
    }
}
