package me.xjqsh.lrtactical.api.item;
import me.xjqsh.lrtactical.api.melee.MeleeAction;
import me.xjqsh.lrtactical.item.melee.CombatData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
/** Scoped substitute for the attack interface, not its production damage/targeting implementation. */
public interface IMeleeWeapon extends ICustomItem {
 boolean canAttack(Player player,ItemStack stack,MeleeAction action);
 int getAttackCoolDown(ItemStack stack,MeleeAction action,int combo);
 int getAttackDelay(ItemStack stack,MeleeAction action,int combo);
 CombatData.MeleeMovement getAttackMovement(ItemStack stack,MeleeAction action,int combo);
 boolean canSprintingAttack();
 int performAttack(ServerPlayer player,ItemStack stack,MeleeAction action,Vec3 origin,Vec3 direction,int combo);
}
