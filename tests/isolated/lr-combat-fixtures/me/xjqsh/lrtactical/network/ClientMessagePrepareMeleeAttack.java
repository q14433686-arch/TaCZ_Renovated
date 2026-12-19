package me.xjqsh.lrtactical.network;
import me.xjqsh.lrtactical.api.melee.MeleeAction; import net.minecraft.world.phys.Vec3;
public record ClientMessagePrepareMeleeAttack(MeleeAction action,Vec3 origin,Vec3 direction) {}
