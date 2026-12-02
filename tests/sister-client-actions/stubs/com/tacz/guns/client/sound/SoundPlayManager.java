package com.tacz.guns.client.sound;
import net.minecraft.client.player.LocalPlayer;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.resource.pojo.data.gun.GunData;
public class SoundPlayManager {
    public static int draws, putAways, fires, dry;
    public static Thread soundThread;
    public static void stopPlayGunSound() { }
    public static void stopPlayGunSound(GunDisplayInstance display, String type) { }
    public static void playDrawSound(LocalPlayer player, GunDisplayInstance display) { soundThread = Thread.currentThread(); draws++; }
    public static void playPutAwaySound(LocalPlayer player, GunDisplayInstance display) { putAways++; }
    public static void playShootSound(LocalPlayer player, GunDisplayInstance display, GunData data) { soundThread = Thread.currentThread(); fires++; }
    public static void playSilenceSound(LocalPlayer player, GunDisplayInstance display, GunData data) { fires++; }
    public static void playDryFireSound(LocalPlayer player, GunDisplayInstance display) { dry++; }
    public static void playReloadSound(LocalPlayer player, GunDisplayInstance display, boolean empty) { }
    public static void playBoltSound(LocalPlayer player, GunDisplayInstance display) { }
}
