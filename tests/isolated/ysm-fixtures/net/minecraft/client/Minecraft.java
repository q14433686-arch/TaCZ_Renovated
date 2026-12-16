package net.minecraft.client;
public class Minecraft {
 public final Options options=new Options();
 public static class Options { public final Camera camera=new Camera(); public Camera getCameraType(){return camera;} }
 public static class Camera { public boolean firstPerson; public boolean isFirstPerson(){return firstPerson;} }
}
