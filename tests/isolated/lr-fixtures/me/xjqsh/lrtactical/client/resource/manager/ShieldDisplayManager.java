package me.xjqsh.lrtactical.client.resource.manager;
import com.google.gson.Gson;
import me.xjqsh.lrtactical.client.resource.display.ShieldDisplayInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
public class ShieldDisplayManager implements PreparableReloadListener {
 public ShieldDisplayManager(Gson gson) {}
 public ShieldDisplayInstance getData(Identifier id){return null;}
}
