package com.tacz.guns.network;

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
        registrar.playToServer(ClientMessagePlayerShoot.TYPE, ClientMessagePlayerShoot.STREAM_CODEC, ClientMessagePlayerShoot::handle);
        registrar.playToServer(ClientMessagePlayerReloadGun.TYPE, ClientMessagePlayerReloadGun.STREAM_CODEC, ClientMessagePlayerReloadGun::handle);
        // New action and confirmation are optional so older NeoForge peers can still connect.
        registrar.optional().playToServer(ClientMessagePlayerUnloadGun.TYPE, ClientMessagePlayerUnloadGun.STREAM_CODEC, ClientMessagePlayerUnloadGun::handle);
        registrar.optional().playToClient(ServerMessageGunUnload.TYPE, ServerMessageGunUnload.STREAM_CODEC, ServerMessageGunUnload::handle);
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
        // Selection of a virtual OEM option is a separately negotiated action; old peers
        // retain the established physical-refit payload and are never sent this channel.
        registrar.optional().playToServer(ClientMessageInstallVirtualAttachment.TYPE, ClientMessageInstallVirtualAttachment.STREAM_CODEC, ClientMessageInstallVirtualAttachment::handle);
        registrar.playToClient(ServerMessageRefreshRefitScreen.TYPE, ServerMessageRefreshRefitScreen.STREAM_CODEC, ServerMessageRefreshRefitScreen::handle);
        registrar.playToServer(ClientMessageUnloadAttachment.TYPE, ClientMessageUnloadAttachment.STREAM_CODEC, ClientMessageUnloadAttachment::handle);
        registrar.playToClient(ServerMessageSwapItem.TYPE, ServerMessageSwapItem.STREAM_CODEC, ServerMessageSwapItem::handle);
        registrar.playToServer(ClientMessagePlayerBoltGun.TYPE, ClientMessagePlayerBoltGun.STREAM_CODEC, ClientMessagePlayerBoltGun::handle);
        registrar.playToClient(ServerMessageLevelUp.TYPE, ServerMessageLevelUp.STREAM_CODEC, ServerMessageLevelUp::handle);
        registrar.playToClient(ServerMessageGunHurt.TYPE, ServerMessageGunHurt.STREAM_CODEC, ServerMessageGunHurt::handle);
        registrar.playToClient(ServerMessageGunKill.TYPE, ServerMessageGunKill.STREAM_CODEC, ServerMessageGunKill::handle);
        registrar.playToClient(ServerMessageUpdateEntityData.TYPE, ServerMessageUpdateEntityData.STREAM_CODEC, ServerMessageUpdateEntityData::handle);
        registrar.playToClient(ServerMessageSyncGunPack.TYPE, ServerMessageSyncGunPack.STREAM_CODEC, ServerMessageSyncGunPack::handle);
        // Optional and separately named: older NeoForge clients keep the original payload.
        registrar.optional().playToClient(ServerMessageSyncGunPackPart.TYPE, ServerMessageSyncGunPackPart.STREAM_CODEC, ServerMessageSyncGunPackPart::handle);
        // The extended 1.2 schema travels only on this distinct optional channel; a client that
        // does not advertise it is still served through the v1 gate, never with truncated data.
        registrar.optional().playToClient(ServerMessageSyncGunPackPartV2.TYPE, ServerMessageSyncGunPackPartV2.STREAM_CODEC, ServerMessageSyncGunPackPartV2::handle);
        // Variant/adapter selection is likewise optional: a peer that does not advertise it
        // simply never sees the refit option buttons, and the server ignores the channel.
        registrar.optional().playToServer(ClientMessageSelectRefitOption.TYPE, ClientMessageSelectRefitOption.STREAM_CODEC, ClientMessageSelectRefitOption::handle);
        registrar.playToServer(ClientMessagePlayerMelee.TYPE, ClientMessagePlayerMelee.STREAM_CODEC, ClientMessagePlayerMelee::handle);

        registrar.playToClient(ServerMessageGunDraw.TYPE, ServerMessageGunDraw.STREAM_CODEC, ServerMessageGunDraw::handle);
        registrar.playToClient(ServerMessageGunFire.TYPE, ServerMessageGunFire.STREAM_CODEC, ServerMessageGunFire::handle);
        registrar.playToClient(ServerMessageGunFireSelect.TYPE, ServerMessageGunFireSelect.STREAM_CODEC, ServerMessageGunFireSelect::handle);
        registrar.playToClient(ServerMessageGunMelee.TYPE, ServerMessageGunMelee.STREAM_CODEC, ServerMessageGunMelee::handle);
        registrar.playToClient(ServerMessageGunReload.TYPE, ServerMessageGunReload.STREAM_CODEC, ServerMessageGunReload::handle);
        registrar.playToClient(ServerMessageGunShoot.TYPE, ServerMessageGunShoot.STREAM_CODEC, ServerMessageGunShoot::handle);
        registrar.playToClient(ServerMessageSyncBaseTimestamp.TYPE, ServerMessageSyncBaseTimestamp.STREAM_CODEC, ServerMessageSyncBaseTimestamp::handle);
        registrar.playToServer(ClientMessageSyncBaseTimestamp.TYPE, ClientMessageSyncBaseTimestamp.STREAM_CODEC, ClientMessageSyncBaseTimestamp::handle);

        registrar.playToServer(ClientMessageLaserColor.TYPE, ClientMessageLaserColor.STREAM_CODEC, ClientMessageLaserColor::handle);
        // 1.2 弹药储运：交互 / 点击 / 内容同步（全部可选通道，老端不受影响）。
        registrar.optional().playToServer(com.tacz.guns.network.message.ClientMessageAmmoStorageClick.TYPE,
                com.tacz.guns.network.message.ClientMessageAmmoStorageClick.STREAM_CODEC,
                com.tacz.guns.network.message.ClientMessageAmmoStorageClick::handle);
        registrar.optional().playToServer(com.tacz.guns.network.message.ClientMessageAmmoStorageInteract.TYPE,
                com.tacz.guns.network.message.ClientMessageAmmoStorageInteract.STREAM_CODEC,
                com.tacz.guns.network.message.ClientMessageAmmoStorageInteract::handle);
        registrar.optional().playToClient(com.tacz.guns.network.message.ServerMessageBulletHitBlock.TYPE,
                com.tacz.guns.network.message.ServerMessageBulletHitBlock.STREAM_CODEC,
                com.tacz.guns.network.message.ServerMessageBulletHitBlock::handle);
        registrar.optional().playToClient(com.tacz.guns.network.message.ServerMessagePackWarnings.TYPE,
                com.tacz.guns.network.message.ServerMessagePackWarnings.STREAM_CODEC,
                com.tacz.guns.network.message.ServerMessagePackWarnings::handle);
        com.tacz.guns.network.message.AnimationParticleMessages.register(registrar);
        com.tacz.guns.network.message.event.ServerMessageGunActionPost.register(registrar);
        registrar.optional().playToClient(com.tacz.guns.network.message.ServerMessageAmmoStorageContents.TYPE,
                com.tacz.guns.network.message.ServerMessageAmmoStorageContents.STREAM_CODEC,
                com.tacz.guns.network.message.ServerMessageAmmoStorageContents::handle);

        final PayloadRegistrar handshakeRegistrar = event.registrar(VERSION).executesOn(HandlerThread.NETWORK);
        handshakeRegistrar.configurationToServer(Acknowledge.TYPE, Acknowledge.STREAM_CODEC, Acknowledge::handle);
        handshakeRegistrar.configurationToClient(ServerMessageSyncedEntityDataMapping.TYPE, ServerMessageSyncedEntityDataMapping.STREAM_CODEC, ServerMessageSyncedEntityDataMapping::handle);
        GunMod.LOGGER.info("WP③ payloads registered (play + configuration), version={}", VERSION);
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
