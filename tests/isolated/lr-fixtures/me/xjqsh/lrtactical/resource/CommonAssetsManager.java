package me.xjqsh.lrtactical.resource;
import java.util.*; import net.minecraft.resources.Identifier;
public final class CommonAssetsManager {
 private static final CommonAssetsManager INSTANCE=new CommonAssetsManager();
 public static final List<String> EVENTS=new ArrayList<>();
 private final Index throwable=new Index("throwable"), melee=new Index("melee"), consumable=new Index("consumable");
 public static CommonAssetsManager get() { return INSTANCE; }
 public Index getThrowableIndexManager() { return throwable; }
 public Index getMeleeIndexManager() { return melee; }
 public Index getConsumableIndexManager() { return consumable; }
 public static class Index { private final String name; Index(String name) { this.name=name; }
  public void fromNetwork(Map<Identifier,String> items) { EVENTS.add(name+":"+items.size()); }
 }
}
