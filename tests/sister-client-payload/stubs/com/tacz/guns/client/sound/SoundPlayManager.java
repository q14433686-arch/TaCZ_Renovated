package com.tacz.guns.client.sound;
import com.tacz.guns.network.message.ServerMessageSound;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
public class SoundPlayManager {
 public static int unloads;
 public static void playMessageSound(ServerMessageSound message) { }
 public static void playUnloadSound(LivingEntity player, Identifier gun, Identifier display) { unloads++; }
}
