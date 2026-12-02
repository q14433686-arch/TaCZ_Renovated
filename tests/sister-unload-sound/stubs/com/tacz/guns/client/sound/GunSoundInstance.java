package com.tacz.guns.client.sound;
import net.minecraft.resources.Identifier; import net.minecraft.sounds.SoundSource; import net.minecraft.world.entity.Entity;
public class GunSoundInstance { public final Identifier sound; public GunSoundInstance(Object type,SoundSource source,float volume,float pitch,Entity owner,int distance,Identifier sound,boolean mono,boolean relative){this.sound=sound;} public void setStop(){} public Identifier getRegistryName(){return sound;} }
