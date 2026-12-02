package com.tacz.guns.network.message.event;
import net.minecraft.resources.Identifier;
public class ServerMessageGunHurt {
 public int bulletId, hurtEntityId, attackerId;
 public Identifier getGunId() { return null; }
 public Identifier getGunDisplayId() { return null; }
 public float getAmount() { return 0; }
 public float getBaseDamage() { return 0; }
 public boolean isHeadShot() { return false; }
 public float getHeadshotMultiplier() { return 0; }
}
