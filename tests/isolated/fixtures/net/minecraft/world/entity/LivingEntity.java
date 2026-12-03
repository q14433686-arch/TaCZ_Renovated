package net.minecraft.world.entity;
import net.minecraft.server.level.ServerLevel; import net.neoforged.neoforge.transfer.ResourceHandler; import net.neoforged.neoforge.transfer.item.ItemResource;
public class LivingEntity { public final ServerLevel level; public ResourceHandler<ItemResource> capability; public boolean checkAmmo=true;
 public LivingEntity(ServerLevel l){level=l;} public ServerLevel level(){return level;}
 public double getX(){return 0;} public double getY(){return 0;} public double getZ(){return 0;}
 public ResourceHandler<ItemResource> getCapability(Object ignored){return capability;} }
