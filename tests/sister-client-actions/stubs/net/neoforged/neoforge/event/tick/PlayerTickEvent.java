package net.neoforged.neoforge.event.tick;
import net.minecraft.world.entity.player.Player;
public class PlayerTickEvent { public static class Pre { private final Player player; public Pre(Player player){this.player=player;} public Player getEntity(){return player;} } }
