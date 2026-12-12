package me.xjqsh.lrtactical.capability;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
/** The real state object retains its owner strongly; this models that lifecycle, not cooldown logic. */
public class CustomItemCoolDowns {
    public final Player owner;
    public int ticks;
    public final java.util.Map<Identifier, Integer> values = new java.util.HashMap<>();
    public CustomItemCoolDowns(Player player) { owner = player; }
    public void tick() { ticks++; }
    public void removeCooldown(Identifier id) { values.remove(id); }
    public void addCooldown(Identifier id, int ticks) { values.put(id, ticks); }
}
