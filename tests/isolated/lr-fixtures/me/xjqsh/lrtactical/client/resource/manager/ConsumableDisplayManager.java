package me.xjqsh.lrtactical.client.resource.manager;
import java.util.Map; import com.google.gson.Gson; import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import me.xjqsh.lrtactical.client.resource.display.ConsumableDisplayInstance;
public class ConsumableDisplayManager implements PreparableReloadListener {
 public ConsumableDisplayManager(Gson gson) {}
 public ConsumableDisplayInstance getData(Identifier id) { return null; }
 public Map<Identifier,ConsumableDisplayInstance> getAllData() { return Map.of(); }
}
