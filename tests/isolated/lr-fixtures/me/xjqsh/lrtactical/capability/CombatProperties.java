package me.xjqsh.lrtactical.capability;
import me.xjqsh.lrtactical.api.melee.MeleeAction;
import net.minecraft.world.entity.player.Player;
/** The real state object retains its owner strongly; this models that lifecycle, not combat logic. */
public class CombatProperties {
    public final Player owner;
    public int ticks;
    public CombatProperties(Player player) { owner = player; }
    public void tick() { ticks++; }
    public int getActionCount(MeleeAction action) { return 0; }
}
