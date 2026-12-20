package me.xjqsh.lrtactical.compat.pal;
import me.xjqsh.lrtactical.api.melee.MeleeAction;
import net.minecraft.client.player.AbstractClientPlayer;
public final class LrPalAnimations {
 public static int attacks;
 public static void init(){}
 public static void playAttack(AbstractClientPlayer player,MeleeAction action,int combo){attacks++;}
}
