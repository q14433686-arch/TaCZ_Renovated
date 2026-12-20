package net.neoforged.neoforge.common;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.api.event.common.GunDrawEvent;
public class NeoForge {
 public static final Bus EVENT_BUS = new Bus();
 public static class Bus {
  public Runnable beforeFire, beforeDraw;
  public GunDrawEvent lastDraw;
  public int beforeCount, afterCount;
  public void post(Object event) {
   if (event instanceof GunDrawEvent draw) { lastDraw = draw; if (beforeDraw != null) beforeDraw.run(); }
   if (event instanceof GunFireEvent) { beforeCount++; if (beforeFire != null) beforeFire.run(); }
   if (event instanceof GunFirePostEvent) afterCount++;
  }
  public void reset() { beforeFire = beforeDraw = null; lastDraw = null; beforeCount = afterCount = 0; }
 }
}
