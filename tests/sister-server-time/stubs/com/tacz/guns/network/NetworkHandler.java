package com.tacz.guns.network; import net.minecraft.server.level.ServerPlayer; import net.minecraft.world.entity.LivingEntity;
public class NetworkHandler { public static int resyncs; public static void sendToClientPlayer(Object message,ServerPlayer p) { resyncs++; } public static void sendToTrackingEntity(Object message,LivingEntity p) {} }
