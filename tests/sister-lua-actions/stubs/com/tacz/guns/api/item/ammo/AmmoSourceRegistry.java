package com.tacz.guns.api.item.ammo;
import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.item.ItemStack;
/** An advisory source may claim availability while delivering fewer or no rounds. */
public class AmmoSourceRegistry {
 public static int available, debited, calls, limit=Integer.MAX_VALUE; public static boolean advertised=true;
 /** Test hook run inside a debit, simulating a provider that rebinds the script API mid-callback. */
 public static Runnable consumeHook;
 public static boolean hasAmmo(LivingEntity e,ItemStack s){return advertised;}
 public static int consumeAmmo(LivingEntity e,ItemStack s,int requested){ calls++; int n=Math.max(0,Math.min(Math.min(requested,available),limit)); available-=n; debited+=n; if (consumeHook!=null) consumeHook.run(); return n; }
}
