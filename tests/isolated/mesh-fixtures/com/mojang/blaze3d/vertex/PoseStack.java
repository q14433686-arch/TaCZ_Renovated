package com.mojang.blaze3d.vertex;
import java.util.*; import org.joml.*;
public class PoseStack {
    private final Deque<Pose> stack = new ArrayDeque<>();
    public PoseStack(){stack.push(new Pose());}
    public Pose last(){return stack.peek();}
    public void pushPose(){stack.push(new Pose(last()));} public void popPose(){stack.pop();}
    public void translate(double x,double y,double z){last().pose().translate((float)x,(float)y,(float)z);}
    public void mulPose(Object rotation) {} public void rotate(Object rotation) {} public void scale(float x,float y,float z) {}
    public static class Pose {
        private final Matrix4f pose; private final Matrix3f normal;
        public Pose(){pose=new Matrix4f();normal=new Matrix3f();}
        public Pose(Pose other){pose=new Matrix4f(other.pose);normal=new Matrix3f(other.normal);}
        public Matrix4f pose(){return pose;} public Matrix3f normal(){return normal;}
    }
}
