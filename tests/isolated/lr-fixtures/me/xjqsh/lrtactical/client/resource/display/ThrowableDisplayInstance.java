package me.xjqsh.lrtactical.client.resource.display;
import java.util.Map;
import net.minecraft.resources.Identifier;
import me.xjqsh.lrtactical.client.audio.ICustomSoundSupplier;
public class ThrowableDisplayInstance implements ICustomSoundSupplier {
 public Map<String,Identifier> sounds=Map.of();
 public Map<String,Identifier> getSounds(){return sounds;}
}
