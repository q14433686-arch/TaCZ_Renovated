package net.minecraft.server.level;
import net.minecraft.world.level.Level; import net.minecraft.world.entity.item.ItemEntity; import java.util.*;
public class ServerLevel extends Level {public boolean accept=true, mutateOnAccept; public final List<ItemEntity> drops=new ArrayList<>();
 public boolean addFreshEntity(ItemEntity e){if(accept){drops.add(e);if(mutateOnAccept)e.stack.count=0;}return accept;} }
