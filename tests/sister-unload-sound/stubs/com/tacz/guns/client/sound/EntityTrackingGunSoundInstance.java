package com.tacz.guns.client.sound;
import net.minecraft.resources.Identifier; import net.minecraft.sounds.SoundSource; import net.minecraft.world.entity.Entity;
public class EntityTrackingGunSoundInstance extends GunSoundInstance { public EntityTrackingGunSoundInstance(Object type,SoundSource source,float volume,float pitch,Entity owner,int distance,Identifier sound,boolean mono){super(type,source,volume,pitch,owner,distance,sound,mono,false);} }
