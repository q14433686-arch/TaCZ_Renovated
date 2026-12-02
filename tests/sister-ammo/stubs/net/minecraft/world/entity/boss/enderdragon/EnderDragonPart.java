package net.minecraft.world.entity.boss.enderdragon;
import net.minecraft.world.entity.Entity;
public final class EnderDragonPart extends Entity {
    public final Entity parentMob;
    public EnderDragonPart(Entity parent, double x) { super(parent.getType(), x); parentMob = parent; }
}
