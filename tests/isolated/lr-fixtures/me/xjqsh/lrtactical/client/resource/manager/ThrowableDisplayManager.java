package me.xjqsh.lrtactical.client.resource.manager;
import java.util.Map; import java.util.HashMap; import com.google.gson.Gson; import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import me.xjqsh.lrtactical.client.resource.display.ThrowableDisplayInstance;
public class ThrowableDisplayManager implements PreparableReloadListener {
 public static final Map<Identifier,ThrowableDisplayInstance> ENTRIES = new HashMap<>();
 public ThrowableDisplayManager(Gson gson) {}
 public ThrowableDisplayInstance getData(Identifier id) { return ENTRIES.get(id); }
 public Map<Identifier,ThrowableDisplayInstance> getAllData() { return ENTRIES; }
}
