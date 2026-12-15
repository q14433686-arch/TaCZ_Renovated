package com.tacz.guns.resource.pojo.data.gun;
import com.tacz.guns.api.item.attachment.AttachmentType; import com.tacz.guns.api.item.gun.FireMode;
import net.minecraft.resources.Identifier; import java.util.List;
public class GunData {
 public final Reload reload=new Reload(); public int max=3; public Bolt bolt=Bolt.CLOSED_BOLT;
 public Reload getReloadData(){return reload;} public Bolt getBolt(){return bolt;} public Identifier getAmmoId(){return Identifier.parse("fixture:ammo");}
 public final java.util.List<AttachmentType> allowed=new java.util.ArrayList<>(List.of(AttachmentType.EXTENDED_MAG));
 public final java.util.Map<AttachmentType,BuiltInAttachment> options=new java.util.EnumMap<>(AttachmentType.class);
 public List<AttachmentType> getAllowAttachments(){return allowed;}
 public java.util.Map<AttachmentType,BuiltInAttachment> getBuiltInAttachmentOptions(){return options;}
 public List<FireMode> getFireModeSet(){return List.of(FireMode.SEMI);} public int getAmmoAmount(){return max;}
 public boolean hasHeatData(){return false;} public int getRoundsPerMinute(FireMode mode){return 300;}
 public boolean isCanCrawl(){return false;}
 public static class Reload { public FeedType type=FeedType.MAGAZINE; public boolean infinite;
  public FeedType getType(){return type;} public boolean isInfinite(){return infinite;} }
}
