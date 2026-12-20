package com.tacz.guns.api;
import java.util.*; import net.minecraft.resources.Identifier; import com.tacz.guns.client.resource.GunDisplayInstance;
public class TimelessAPI { public static GunDisplayInstance display; public static Identifier seenDisplay,seenGun;
 public static Optional<GunDisplayInstance> getGunDisplay(Identifier displayId,Identifier gunId){seenDisplay=displayId;seenGun=gunId;return Optional.ofNullable(display);}
 public static Optional<AttachmentIndex> getClientAttachmentIndex(Identifier id){return Optional.empty();}
 public static class AttachmentIndex { public Map<String,Identifier> getSounds(){return Map.of();} public Map<String,com.tacz.guns.client.resource.pojo.display.SoundData> getSoundData(){return Map.of();} }
}
