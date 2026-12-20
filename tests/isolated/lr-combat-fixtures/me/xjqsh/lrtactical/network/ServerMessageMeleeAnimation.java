package me.xjqsh.lrtactical.network;
import me.xjqsh.lrtactical.api.melee.MeleeAction;
public record ServerMessageMeleeAnimation(int entityId,MeleeAction action,int combo) {}
