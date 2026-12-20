package com.tacz.guns.api.item.gun;
import com.tacz.guns.api.GunProperty; import com.tacz.guns.entity.EntityKineticBullet; import com.tacz.guns.entity.shooter.ShooterDataHolder; import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.resources.Identifier; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.item.ItemStack;
import com.tacz.guns.api.entity.ReloadState; import com.tacz.guns.api.item.IGun; import java.util.function.Supplier;
/** Mutable gun fixture. The production source registry and settlement have independent tests. */
public class AbstractGunItem implements IGun {
 public static class Properties { public Properties stacksTo(int n){return this;} }
 public AbstractGunItem(){} public AbstractGunItem(Properties properties){}
 public int magazine,reserve,unloadCalls,unloadResult,lastUnloadAmount,fallbackCalls; public boolean chamber,dummy,inventory,lastUnloadChamber,scoped,overheatLocked; public float heat; public FireMode mode=FireMode.SEMI;
 public void inventoryTick(ItemStack s,net.minecraft.server.level.ServerLevel l,net.minecraft.world.entity.Entity e,net.minecraft.world.entity.EquipmentSlot slot){}
 public Identifier getGunId(ItemStack s){return Identifier.parse("tacz:test");} public Identifier getGunDisplayId(ItemStack s){return getGunId(s);}
 public int getCurrentAmmoCount(ItemStack s){return magazine;} public void setCurrentAmmoCount(ItemStack s,int n){magazine=n;} public void reduceCurrentAmmoCount(ItemStack s){magazine--;}
 public boolean hasBulletInBarrel(ItemStack s){return chamber;} public void setBulletInBarrel(ItemStack s,boolean b){chamber=b;}
 public boolean useDummyAmmo(ItemStack s){return dummy;} public boolean useInventoryAmmo(ItemStack s){return inventory;}
 public int getDummyAmmoAmount(ItemStack s){return reserve;} public int findAndExtractDummyAmmo(ItemStack s,int n){int v=Math.min(Math.max(0,reserve),n);reserve-=v;return v;}
 public Runnable availabilityHook;
 public boolean hasInventoryAmmo(LivingEntity e,ItemStack s,boolean check){if(availabilityHook!=null) availabilityHook.run();return true;}
 public FireMode getFireMode(ItemStack s){return mode;} public void setFireMode(ItemStack s,FireMode m){mode=m;}
 public int unloadAmmo(ItemStack s,LivingEntity e,boolean b,int amount){unloadCalls++; lastUnloadChamber=b; lastUnloadAmount=amount; return unloadResult;}
 public void unloadAmmo(ShooterDataHolder d,ItemStack s,LivingEntity e){fallbackCalls++; unloadAmmo(s,e,true,-1);}
 public boolean startBolt(ShooterDataHolder d,ItemStack s,LivingEntity e){return true;} public boolean tickBolt(ShooterDataHolder d,ItemStack s,LivingEntity e){return false;}
 public void shoot(ShooterDataHolder d,ItemStack s,Supplier<Float> p,Supplier<Float> y,LivingEntity e){}
 public boolean startReload(ShooterDataHolder d,ItemStack s,LivingEntity e){return true;} public ReloadState tickReload(ShooterDataHolder d,ItemStack s,LivingEntity e){return new ReloadState();}
 public void interruptReload(ShooterDataHolder d,ItemStack s,LivingEntity e){} public void melee(ShooterDataHolder d,LivingEntity e,ItemStack s){} public void tickHeat(ShooterDataHolder d,ItemStack s,LivingEntity e){}
 public void fireSelect(ShooterDataHolder d,ItemStack s){} public int getLevel(int exp){return 0;} public int getExp(int level){return 0;} public int getMaxLevel(){return 0;}
 public Identifier getAttachmentId(ItemStack s,AttachmentType t){return Identifier.parse(scoped ? "fixture:scope" : "tacz:empty");}
 public float getHeatAmount(ItemStack s){return heat;} public void setHeatAmount(ItemStack s,float a){heat=a;} public boolean isOverheatLocked(ItemStack s){return overheatLocked;} public void setOverheatLocked(ItemStack s,boolean b){overheatLocked=b;}
 public <T> T modifyProperty(ShooterDataHolder d,ItemStack s,LivingEntity e,GunProperty<?> p,Class<T> t,T v){return v;}
 public <T> T modifyProperty(ShooterDataHolder d,ItemStack s,LivingEntity e,String p,Class<T> t,T v){return v;}
 public Runnable spreadHook; public int spreadCalls; public void doBulletSpread(ShooterDataHolder d,ItemStack s,LivingEntity e,net.minecraft.world.entity.projectile.Projectile b,int i,float speed,float inaccuracy,float pitch,float yaw){spreadCalls++; if(spreadHook!=null)spreadHook.run();}
}
