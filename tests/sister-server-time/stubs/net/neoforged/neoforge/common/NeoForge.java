package net.neoforged.neoforge.common;
public class NeoForge { public static final Bus EVENT_BUS=new Bus(); public static class Bus {
 public boolean cancelReload;
 public Runnable beforeShoot, beforeReload;
 public int gunFinishReloadCount;
 public void post(Object event) {
  if (event instanceof com.tacz.guns.api.event.common.GunReloadEvent reload) {
   reload.setCanceled(cancelReload); if(beforeReload!=null) beforeReload.run();
  }
  if (event instanceof com.tacz.guns.api.event.common.GunShootEvent && beforeShoot != null) beforeShoot.run();
  if (event instanceof com.tacz.guns.api.event.common.GunFinishReloadEvent) gunFinishReloadCount++;
 }
} }
