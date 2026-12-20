package com.tacz.guns.network;
import net.minecraft.server.level.ServerPlayer; import net.minecraft.world.entity.LivingEntity;
import com.tacz.guns.network.message.event.ServerMessageGunShoot;
import com.tacz.guns.network.message.event.ServerMessageGunReload;
public class NetworkHandler {
 public static int resyncs, shots, reloads;
 public static void sendToClientPlayer(Object message,ServerPlayer p) { resyncs++; }
 public static void sendToTrackingEntity(Object message,LivingEntity p) { if(message instanceof ServerMessageGunShoot) shots++; if(message instanceof ServerMessageGunReload) reloads++; }
}
