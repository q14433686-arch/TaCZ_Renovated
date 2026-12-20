package me.xjqsh.lrtactical.client.resource.manager;
import java.util.Map; import java.util.HashMap; import com.google.gson.Gson; import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import me.xjqsh.lrtactical.client.resource.display.MeleeDisplayInstance;
public class MeleeDisplayManager implements PreparableReloadListener {
 public static final Map<Identifier,MeleeDisplayInstance> ENTRIES = new HashMap<>();
 public MeleeDisplayManager(Gson gson) {}
 public MeleeDisplayInstance getData(Identifier id) { return ENTRIES.get(id); }
 public Map<Identifier,MeleeDisplayInstance> getAllData() { return ENTRIES; }
}
