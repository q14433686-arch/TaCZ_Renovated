package com.tacz.guns.resource;
import com.google.gson.*; import com.tacz.guns.resource.network.CommonNetworkCache;
import com.tacz.guns.resource.serialize.CommonGunIndexSerializer;
import com.tacz.guns.resource.pojo.data.gun.GunData; import com.tacz.guns.resource.pojo.data.attachment.AttachmentData;
import com.tacz.guns.resource.pojo.data.block.BlockData; import com.tacz.guns.resource.pojo.data.recipe.TableRecipe;
import com.tacz.guns.resource.index.*; import com.tacz.guns.resource.filter.RecipeFilter;
import net.minecraft.resources.Identifier; import org.luaj.vm2.LuaTable; import java.util.*;
public class CommonAssetsManager implements ICommonResourceProvider {
 public static CommonAssetsManager INSTANCE;
 public static final Gson GSON=new GsonBuilder().registerTypeAdapter(Identifier.class,
  (JsonDeserializer<Identifier>)(json,type,ctx)->{String[] p=json.getAsString().split(":",2); return Identifier.fromNamespaceAndPath(p[0],p[1]);})
  .registerTypeAdapter(CommonGunIndex.class,new CommonGunIndexSerializer()).create();
 public final Map<Identifier,GunData> data=new HashMap<>(); public final Map<Identifier,LuaTable> scripts=new HashMap<>();
 public static ICommonResourceProvider get(){return INSTANCE==null?CommonNetworkCache.INSTANCE:INSTANCE;}
 public GunData getGunData(Identifier id){return data.get(id);} public LuaTable getScript(Identifier id){return scripts.get(id);}
 public AttachmentData getAttachmentData(Identifier id){return null;} public BlockData getBlockData(Identifier id){return null;}
 public RecipeFilter getRecipeFilter(Identifier id){return null;} public CommonGunIndex getGunIndex(Identifier id){return null;}
 public CommonAmmoIndex getAmmoIndex(Identifier id){return null;} public CommonAttachmentIndex getAttachmentIndex(Identifier id){return null;}
 public CommonBlockIndex getBlockIndex(Identifier id){return null;} public TableRecipe getTableRecipe(Identifier id){return null;}
 public Set<Map.Entry<Identifier,CommonGunIndex>> getAllGuns(){return Set.of();}
 public Set<Map.Entry<Identifier,CommonAmmoIndex>> getAllAmmos(){return Set.of();}
 public Set<Map.Entry<Identifier,CommonAttachmentIndex>> getAllAttachments(){return Set.of();}
 public Set<Map.Entry<Identifier,CommonBlockIndex>> getAllBlocks(){return Set.of();}
 public Set<Map.Entry<Identifier,TableRecipe>> getAllTableRecipes(){return Set.of();}
 public Set<String> getAttachmentTags(Identifier id){return Set.of();} public Set<String> getAllowAttachmentTags(Identifier id){return Set.of();}
}
