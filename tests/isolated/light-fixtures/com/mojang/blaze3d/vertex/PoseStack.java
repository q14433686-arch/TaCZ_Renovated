package com.mojang.blaze3d.vertex; import org.joml.Matrix4f;
public class PoseStack { private final Pose pose=new Pose(); public Pose last(){return pose;} public void pushPose(){} public void popPose(){} public void translate(double x,double y,double z){} public void mulPose(Object o){} public void scale(float x,float y,float z){}
 public static class Pose { public Matrix4f pose(){return new Matrix4f();} public Pose copy(){return new Pose();} }
}
