package com.mojang.blaze3d.vertex;
import org.joml.Matrix4f;
import java.util.*;
public class PoseStack {
    private final Pose pose=new Pose(); private final Deque<double[]> translations=new ArrayDeque<>();
    public double x,y,z;
    public Pose last(){return pose;}
    public void pushPose(){translations.push(new double[]{x,y,z});}
    public void popPose(){double[] a=translations.pop();x=a[0];y=a[1];z=a[2];}
    public void translate(double x,double y,double z){this.x+=x;this.y+=y;this.z+=z;}
    public void mulPose(Object rotation) {} public void rotate(Object o){} public void scale(float x,float y,float z){}
    public static class Pose { public Matrix4f pose(){return new Matrix4f();} public Pose copy(){return new Pose();} }
}
