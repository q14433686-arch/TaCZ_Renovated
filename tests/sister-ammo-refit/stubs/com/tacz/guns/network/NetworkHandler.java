package com.tacz.guns.network;
import net.minecraft.server.level.ServerPlayer;
public class NetworkHandler {
 public static int sent; public static Object last;
 public static void sendToClientPlayer(Object message,ServerPlayer player){sent++; last=message;}
}
