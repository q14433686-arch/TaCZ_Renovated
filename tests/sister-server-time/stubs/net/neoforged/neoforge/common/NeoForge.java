package net.neoforged.neoforge.common;
public class NeoForge { public static final Bus EVENT_BUS=new Bus(); public static class Bus {
 public boolean cancelReload;
 public int gunFinishReloadCount;
 public void post(Object event) {
  if (event instanceof com.tacz.guns.api.event.common.GunReloadEvent reload) reload.setCanceled(cancelReload);
  if (event instanceof com.tacz.guns.api.event.common.GunFinishReloadEvent) gunFinishReloadCount++;
 }
} }
