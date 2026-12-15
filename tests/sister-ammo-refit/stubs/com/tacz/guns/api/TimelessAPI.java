package com.tacz.guns.api;
import java.util.*; import net.minecraft.resources.Identifier; import com.tacz.guns.resource.index.CommonGunIndex;
public class TimelessAPI { public static final CommonGunIndex INDEX=new CommonGunIndex(); public static boolean gunAvailable=true, ammoAvailable=true, listEnabled;
 public static Optional<CommonGunIndex> getCommonGunIndex(Identifier id){return gunAvailable?Optional.of(INDEX):Optional.empty();}
 public static Optional<com.tacz.guns.resource.index.CommonAttachmentIndex> getCommonAttachmentIndex(Identifier id){
  var type=com.tacz.guns.api.item.builder.AttachmentItemBuilder.PART_TYPES.get(id);
  return type==null?Optional.empty():Optional.of(new com.tacz.guns.resource.index.CommonAttachmentIndex(type,com.tacz.guns.api.item.builder.AttachmentItemBuilder.PART_SORTS.getOrDefault(id,0)));
 }
 public static Optional<AmmoIndex> getCommonAmmoIndex(Identifier id){return ammoAvailable?Optional.of(new AmmoIndex()):Optional.empty();}
 public static List<Map.Entry<Identifier,CommonGunIndex>> getAllCommonGunIndex(){return listEnabled?List.of(Map.entry(Identifier.parse("fixture:gun"),INDEX)):List.of();}
 public static class AmmoIndex { public int getStackSize(){return 16;} }
}
