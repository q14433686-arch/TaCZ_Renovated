package me.xjqsh.lrtactical.client.resource.manager;
import java.util.Map; import com.google.gson.Gson; import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import me.xjqsh.lrtactical.client.resource.display.ThrowableDisplayInstance;
public class ThrowableDisplayManager implements PreparableReloadListener {
 public ThrowableDisplayManager(Gson gson) {}
 public ThrowableDisplayInstance getData(Identifier id) { return null; }
 public Map<Identifier,ThrowableDisplayInstance> getAllData() { return Map.of(); }
}
