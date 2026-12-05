package com.tacz.guns.network;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import com.tacz.guns.GunMod;
import com.tacz.guns.network.message.*;
import com.tacz.guns.network.message.event.*;
import com.tacz.guns.network.message.handshake.Acknowledge;
import com.tacz.guns.network.message.handshake.ServerMessageSyncedEntityDataMapping;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ConfigurationTask;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.configuration.ICustomConfigurationTask;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.HandlerThread;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public class NetworkHandler {
    private static final String VERSION = "1.0.5";

    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(VERSION);
        // 1.2.0 新增载荷：独立版本 + optional —— 对端（1.1.8 客户端/服务端）没有这些通道时连接仍可建立，
        // 发送前用 ServerGamePacketListenerImpl#hasChannel / ICommonPacketListener#hasChannel 探测
        // （等价姊妹线 Fabric 的 canSend 协商）。既有载荷线格式未变，保持 VERSION=1.0.5。
        final PayloadRegistrar neo262 = registrar.optional();
        final PayloadRegistrar v120 = registrar.versioned("1.2.0").optional();
        registrar.playToServer(ClientMessagePlayerShoot.TYPE, ClientMessagePlayerShoot.STREAM_CODEC, ClientMessagePlayerShoot::handle);
        registrar.playToServer(ClientMessagePlayerReloadGun.TYPE, ClientMessagePlayerReloadGun.STREAM_CODEC, ClientMessagePlayerReloadGun::handle);
        registrar.playToServer(ClientMessagePlayerCancelReload.TYPE, ClientMessagePlayerCancelReload.STREAM_CODEC, ClientMessagePlayerCancelReload::handle);
        registrar.playToServer(ClientMessagePlayerFireSelect.TYPE, ClientMessagePlayerFireSelect.STREAM_CODEC, ClientMessagePlayerFireSelect::handle);
        registrar.playToServer(ClientMessagePlayerAim.TYPE, ClientMessagePlayerAim.STREAM_CODEC, ClientMessagePlayerAim::handle);
        registrar.playToServer(ClientMessagePlayerCrawl.TYPE, ClientMessagePlayerCrawl.STREAM_CODEC, ClientMessagePlayerCrawl::handle);
        registrar.playToServer(ClientMessagePlayerDrawGun.TYPE, ClientMessagePlayerDrawGun.STREAM_CODEC, ClientMessagePlayerDrawGun::handle);
        registrar.playToClient(ServerMessageSound.TYPE, ServerMessageSound.STREAM_CODEC, ServerMessageSound::handle);
        registrar.playToServer(ClientMessageCraft.TYPE, ClientMessageCraft.STREAM_CODEC, ClientMessageCraft::handle);
        registrar.playToClient(ServerMessageCraft.TYPE, ServerMessageCraft.STREAM_CODEC, ServerMessageCraft::handle);
        registrar.playToServer(ClientMessagePlayerZoom.TYPE, ClientMessagePlayerZoom.STREAM_CODEC, ClientMessagePlayerZoom::handle);
        registrar.playToServer(ClientMessageRefitGun.TYPE, ClientMessageRefitGun.STREAM_CODEC, ClientMessageRefitGun::handle);
        registrar.playToClient(ServerMessageRefreshRefitScreen.TYPE, ServerMessageRefreshRefitScreen.STREAM_CODEC, ServerMessageRefreshRefitScreen::handle);
        registrar.playToServer(ClientMessageUnloadAttachment.TYPE, ClientMessageUnloadAttachment.STREAM_CODEC, ClientMessageUnloadAttachment::handle);
        registrar.playToClient(ServerMessageSwapItem.TYPE, ServerMessageSwapItem.STREAM_CODEC, ServerMessageSwapItem::handle);
        registrar.playToServer(ClientMessagePlayerBoltGun.TYPE, ClientMessagePlayerBoltGun.STREAM_CODEC, ClientMessagePlayerBoltGun::handle);
        registrar.playToClient(ServerMessageLevelUp.TYPE, ServerMessageLevelUp.STREAM_CODEC, ServerMessageLevelUp::handle);
        registrar.playToClient(ServerMessageGunHurt.TYPE, ServerMessageGunHurt.STREAM_CODEC, ServerMessageGunHurt::handle);
        registrar.playToClient(ServerMessageGunKill.TYPE, ServerMessageGunKill.STREAM_CODEC, ServerMessageGunKill::handle);
        registrar.playToClient(ServerMessageUpdateEntityData.TYPE, ServerMessageUpdateEntityData.STREAM_CODEC, ServerMessageUpdateEntityData::handle);
        registrar.playToClient(ServerMessageSyncGunPack.TYPE, ServerMessageSyncGunPack.STREAM_CODEC, ServerMessageSyncGunPack::handle);
        registrar.playToServer(ClientMessagePlayerMelee.TYPE, ClientMessagePlayerMelee.STREAM_CODEC, ClientMessagePlayerMelee::handle);

        // ---- 1.2.0 新增的 S2C ----
        v120.playToClient(AnimationParticleMessages.Delivery.TYPE, AnimationParticleMessages.Delivery.CODEC, AnimationParticleMessages::handleDelivery);
        v120.playToClient(ServerMessagePackWarnings.TYPE, ServerMessagePackWarnings.CODEC, ServerMessagePackWarnings::handle);
        v120.playToClient(ServerMessageBulletHitBlock.TYPE, ServerMessageBulletHitBlock.STREAM_CODEC, ServerMessageBulletHitBlock::handle);
        v120.playToClient(ServerMessageBulletHitBlock.Incendiary.TYPE, ServerMessageBulletHitBlock.Incendiary.CODEC, ServerMessageBulletHitBlock::handleIncendiary);
        v120.playToClient(ServerMessageSyncGunPackPart.TYPE, ServerMessageSyncGunPackPart.CODEC, ServerMessageSyncGunPackPart::handle);
        neo262.playToClient(ServerMessageSyncGunPackPart.Neo262V1.TYPE, ServerMessageSyncGunPackPart.Neo262V1.CODEC, ServerMessageSyncGunPackPart::handleNeo262V1);
        neo262.playToClient(ServerMessageSyncGunPackPartV2.TYPE, ServerMessageSyncGunPackPartV2.STREAM_CODEC, ServerMessageSyncGunPackPartV2::handle);
        v120.playToClient(ServerMessageSyncGunPackPart.Extended.TYPE, ServerMessageSyncGunPackPart.Extended.CODEC, ServerMessageSyncGunPackPart::handleExtended);
        v120.playToClient(ServerMessageGunActionPost.TYPE, ServerMessageGunActionPost.CODEC, ServerMessageGunActionPost::handle);
        v120.playToClient(ServerMessageAmmoStorageContents.TYPE, ServerMessageAmmoStorageContents.STREAM_CODEC, ServerMessageAmmoStorageContents::handle);
        neo262.playToClient(ServerMessageGunUnload.TYPE, ServerMessageGunUnload.STREAM_CODEC, ServerMessageGunUnload::handle);
        registrar.playToClient(ServerMessageGunDraw.TYPE, ServerMessageGunDraw.STREAM_CODEC, ServerMessageGunDraw::handle);
        registrar.playToClient(ServerMessageGunFire.TYPE, ServerMessageGunFire.STREAM_CODEC, ServerMessageGunFire::handle);
        registrar.playToClient(ServerMessageGunFireSelect.TYPE, ServerMessageGunFireSelect.STREAM_CODEC, ServerMessageGunFireSelect::handle);
        registrar.playToClient(ServerMessageGunMelee.TYPE, ServerMessageGunMelee.STREAM_CODEC, ServerMessageGunMelee::handle);
        registrar.playToClient(ServerMessageGunReload.TYPE, ServerMessageGunReload.STREAM_CODEC, ServerMessageGunReload::handle);
        registrar.playToClient(ServerMessageGunShoot.TYPE, ServerMessageGunShoot.STREAM_CODEC, ServerMessageGunShoot::handle);
        registrar.playToClient(ServerMessageSyncBaseTimestamp.TYPE, ServerMessageSyncBaseTimestamp.STREAM_CODEC, ServerMessageSyncBaseTimestamp::handle);
        registrar.playToServer(ClientMessageSyncBaseTimestamp.TYPE, ClientMessageSyncBaseTimestamp.STREAM_CODEC, ClientMessageSyncBaseTimestamp::handle);

        registrar.playToServer(ClientMessageLaserColor.TYPE, ClientMessageLaserColor.STREAM_CODEC, ClientMessageLaserColor::handle);
        // ---- 1.2.0 新增/变更的 C2S ----
        v120.playToServer(AnimationParticleMessages.Request.TYPE, AnimationParticleMessages.Request.CODEC, AnimationParticleMessages::handleRequest);
        v120.playToServer(ClientMessageAmmoStorageClick.TYPE, ClientMessageAmmoStorageClick.STREAM_CODEC, ClientMessageAmmoStorageClick::handle);
        v120.playToServer(ClientMessageAmmoStorageInteract.TYPE, ClientMessageAmmoStorageInteract.STREAM_CODEC, ClientMessageAmmoStorageInteract::handle);
        neo262.playToServer(ClientMessagePlayerUnloadGun.TYPE, ClientMessagePlayerUnloadGun.STREAM_CODEC, ClientMessagePlayerUnloadGun::handle);
        neo262.playToServer(ClientMessageSelectRefitOption.TYPE, ClientMessageSelectRefitOption.CODEC, ClientMessageSelectRefitOption::handle);
        neo262.playToServer(ClientMessageInstallVirtualAttachment.Neo262.TYPE, ClientMessageInstallVirtualAttachment.Neo262.CODEC, ClientMessageInstallVirtualAttachment::handleNeo262);
        v120.playToServer(ClientMessageInstallVirtualAttachment.TYPE, ClientMessageInstallVirtualAttachment.CODEC, ClientMessageInstallVirtualAttachment::handle);

        final PayloadRegistrar handshakeRegistrar = event.registrar(VERSION).executesOn(HandlerThread.NETWORK);
        handshakeRegistrar.configurationToServer(Acknowledge.TYPE, Acknowledge.STREAM_CODEC, Acknowledge::handle);
        handshakeRegistrar.configurationToClient(ServerMessageSyncedEntityDataMapping.TYPE, ServerMessageSyncedEntityDataMapping.STREAM_CODEC, ServerMessageSyncedEntityDataMapping::handle);
        GunMod.LOGGER.info("WP③ payloads registered (play + configuration), version={}", VERSION);
    }

    /**
     * 1.2.0：玩家进服时，把「服务端枪包里需要转换的包名」推给客户端（姊妹线
     * {@code ServerPlayConnectionEvents.JOIN} 的等价物；本线改用游戏总线的
     * {@link PlayerEvent.PlayerLoggedInEvent}，由 {@code GunMod} 注册）。
     *
     * <p>只在列表非空、且对端确实声明了 {@code tacz:pack_warnings} 通道（1.2.0 可选载荷）
     * 时才发送 —— 1.1.8 客户端没有这个通道，不能给它发未注册的载荷。</p>
     */
    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        java.util.List<String> names = com.tacz.guns.resource.GunPackLoader.INSTANCE
                .getPacksNeedingConversion(net.minecraft.server.packs.PackType.SERVER_DATA);
        if (!names.isEmpty() && player.connection.hasChannel(ServerMessagePackWarnings.TYPE)) {
            PacketDistributor.sendToPlayer(player, new ServerMessagePackWarnings(names));
        }
    }

    @SubscribeEvent
    public static void registerConfigurationTasks(RegisterConfigurationTasksEvent event) {
        event.register(new Task());
    }

    public static void sendToServer(CustomPacketPayload message) {
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(message);
    }

    public static void sendToClientPlayer(CustomPacketPayload message, Player player) {
        PacketDistributor.sendToPlayer((ServerPlayer) player, message);
    }

    /**
     * 发送给所有监听此实体的玩家
     */
    public static void sendToTrackingEntityAndSelf(Entity centerEntity, CustomPacketPayload message) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(centerEntity, message);
    }

    public static void sendToAllPlayers(CustomPacketPayload message) {
        PacketDistributor.sendToAllPlayers(message);
    }

    public static void sendToTrackingEntity(CustomPacketPayload message, final Entity centerEntity) {
        PacketDistributor.sendToPlayersTrackingEntity(centerEntity, message);
    }

    public static void sendToDimension(CustomPacketPayload message, final Entity centerEntity) {
        Level level = centerEntity.level();
        PacketDistributor.sendToPlayersInDimension((ServerLevel) level, message);
    }

    public static class Task implements ICustomConfigurationTask {
        public static final ConfigurationTask.Type TYPE = new ConfigurationTask.Type(
            Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "configuration")
        );

        @Override
        public @NotNull ConfigurationTask.Type type() {
            return TYPE;
        }

        @Override
        public void run(@NotNull Consumer<CustomPacketPayload> consumer) {
            consumer.accept(new ServerMessageSyncedEntityDataMapping());
        }
    }
}
