package net.neoforged.neoforge.network;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
public final class PacketDistributor {
 public static void sendToPlayersNear(ServerLevel level, ServerPlayer except, double x,double y,double z,double radius, CustomPacketPayload... payloads) {}
}
