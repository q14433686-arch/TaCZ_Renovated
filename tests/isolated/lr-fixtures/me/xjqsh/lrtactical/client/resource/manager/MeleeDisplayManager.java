package me.xjqsh.lrtactical.client.resource.manager;
import java.util.Map; import com.google.gson.Gson; import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import me.xjqsh.lrtactical.client.resource.display.MeleeDisplayInstance;
public class MeleeDisplayManager implements PreparableReloadListener {
 public MeleeDisplayManager(Gson gson) {}
 public MeleeDisplayInstance getData(Identifier id) { return null; }
 public Map<Identifier,MeleeDisplayInstance> getAllData() { return Map.of(); }
}
