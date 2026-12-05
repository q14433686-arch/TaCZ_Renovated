package net.minecraft.world.phys;
import net.minecraft.core.*; public final class BlockHitResult extends HitResult {
 private final BlockPos pos; private final Direction face; private final Vec3 location;
 public BlockHitResult(Type t,BlockPos p,Direction d,Vec3 loc){super(t);pos=p;face=d;location=loc;}
 public BlockPos getBlockPos(){return pos;} public Direction getDirection(){return face;} public Vec3 getLocation(){return location;}
}
