package net.minecraft.client;
import java.util.*;
import net.minecraft.resources.Identifier;
import com.tacz.guns.client.sound.GunSoundInstance;
public final class Minecraft {
 private static final Minecraft INSTANCE=new Minecraft(); public static Minecraft getInstance(){return INSTANCE;}
 public net.minecraft.client.player.LocalPlayer player; public net.minecraft.client.multiplayer.ClientLevel level;
 public final ResourceManager resources=new ResourceManager(); public final SoundEngine sound=new SoundEngine();
 public ResourceManager getResourceManager(){return resources;} public SoundEngine getSoundManager(){return sound;}
 public static class ResourceManager { public final Set<Identifier> available=new HashSet<>(); public Optional<Object> getResource(Identifier id){return available.contains(id)?Optional.of(new Object()):Optional.empty();} }
 public static class SoundEngine { public final List<GunSoundInstance> played=new ArrayList<>(); public void play(GunSoundInstance s){played.add(s);} public boolean isActive(GunSoundInstance s){return true;} public Object getSoundEvent(Identifier id){return null;} }
}
