package me.xjqsh.lrtactical.init;
import java.util.IdentityHashMap; import java.util.Map;
import me.xjqsh.lrtactical.capability.CombatProperties; import net.minecraft.world.entity.player.Player;
public final class ModCapabilities {
 private static final Map<Player,CombatProperties> VALUES=new IdentityHashMap<>();
 public static CombatProperties combatProperties(Player p){return VALUES.computeIfAbsent(p,CombatProperties::new);}
 public static void clear(){VALUES.clear();}
}
