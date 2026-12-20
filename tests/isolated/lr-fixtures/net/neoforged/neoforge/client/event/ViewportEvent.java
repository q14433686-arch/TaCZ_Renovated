package net.neoforged.neoforge.client.event;
public class ViewportEvent {
 public static class ComputeCameraAngles {
  private final float partial; private float yaw,pitch,roll;
  public ComputeCameraAngles(float partial){this.partial=partial;}
  public float getPartialTick(){return partial;}
  public float getYaw(){return yaw;} public void setYaw(float v){yaw=v;}
  public float getPitch(){return pitch;} public void setPitch(float v){pitch=v;}
  public float getRoll(){return roll;} public void setRoll(float v){roll=v;}
 }
}
