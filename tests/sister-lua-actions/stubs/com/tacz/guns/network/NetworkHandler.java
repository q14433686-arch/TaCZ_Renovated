package com.tacz.guns.network;
import net.minecraft.world.entity.LivingEntity;
import com.tacz.guns.network.message.event.ServerMessageGunFire;
import com.tacz.guns.network.message.event.ServerMessageGunDraw;
public class NetworkHandler {
 public static int fires, draws;
 public static void sendToTrackingEntity(Object m,LivingEntity e){if(m instanceof ServerMessageGunFire)fires++; if(m instanceof ServerMessageGunDraw)draws++;}
}
