package com.tacz.guns.network;
import java.util.ArrayList; import java.util.List;
import net.minecraft.world.entity.player.Player;
public final class NetworkHandler {
 public static final List<Object> MESSAGES = new ArrayList<>();
 public static void sendToServer(Object message){MESSAGES.add(message);}
 public static void sendToTrackingEntity(Object message,Player player){MESSAGES.add(message);}
}
