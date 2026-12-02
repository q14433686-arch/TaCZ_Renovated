package com.tacz.guns.api;
import java.util.*; import net.minecraft.resources.Identifier; import com.tacz.guns.resource.index.CommonGunIndex;
public class TimelessAPI { public static CommonGunIndex index=new CommonGunIndex();
 public static Optional<CommonGunIndex> getCommonGunIndex(Identifier id){return Optional.ofNullable(index);}
 public static Optional<AttachmentIndex> getCommonAttachmentIndex(Identifier id){return Optional.empty();}
 public static class AttachmentIndex { public AttachmentData getData(){return new AttachmentData();} }
 public static class AttachmentData { public com.tacz.guns.resource.pojo.data.attachment.MeleeData getMeleeData(){return null;} }
}
