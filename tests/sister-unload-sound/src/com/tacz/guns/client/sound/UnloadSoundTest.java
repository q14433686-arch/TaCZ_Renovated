package com.tacz.guns.client.sound;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.sound.SoundManager;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

/** Execute the production sound manager with resource and audio-engine doubles. */
public final class UnloadSoundTest {
 private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 private static Identifier id(String ns,String path){return Identifier.fromNamespaceAndPath(ns,path);}
 public static void main(String[] args){
  Minecraft mc=Minecraft.getInstance(); LivingEntity player=new LivingEntity();
  Identifier gun=id("fixture","gun"), display=id("fixture","display"), fallback=id("tacz","attachments/attachment_general_uninstall"), custom=id("fixture","unload");
  mc.resources.available.add(id("tacz","tacz_sounds/attachments/attachment_general_uninstall.ogg"));
  mc.resources.available.add(id("fixture","tacz_sounds/unload.ogg"));
  TimelessAPI.display=new GunDisplayInstance(); TimelessAPI.display.sounds.put(SoundManager.UNLOAD_SOUND,custom);
  SoundPlayManager.playUnloadSound(player,gun,display);
  check(mc.sound.played.size()==1 && mc.sound.played.get(0).sound.equals(custom)
       && TimelessAPI.seenGun.equals(gun) && TimelessAPI.seenDisplay.equals(display),"explicit gun-pack unload sound wins");
  TimelessAPI.display.sounds.clear(); SoundPlayManager.playUnloadSound(player,gun,display);
  check(mc.sound.played.size()==2 && mc.sound.played.get(1).sound.equals(fallback),"missing sound key falls back");
  TimelessAPI.display=null; SoundPlayManager.playUnloadSound(player,gun,display);
  check(mc.sound.played.size()==3 && mc.sound.played.get(2).sound.equals(fallback),"missing display falls back");
  TimelessAPI.display=new GunDisplayInstance(); TimelessAPI.display.sounds.put(SoundManager.UNLOAD_SOUND,id("fixture","missing"));
  SoundPlayManager.playUnloadSound(player,gun,display);
  check(mc.sound.played.size()==3,"explicit but missing resource is skipped rather than substituted");
  System.out.println("Production unload sound selection and fallback passed with client audio doubles");
 }
}
