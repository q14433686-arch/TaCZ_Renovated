package com.tacz.guns.client.model.listener.camera;
import org.joml.Quaternionf;
public class CameraAnimationObject {
    public Quaternionf rotationQuaternion=new Quaternionf(); public Node cameraRenderer=new Node();
    public static class Node {
        public float x,y,z;
        public float getRotateAngleX(){return x;} public float getRotateAngleY(){return y;} public float getRotateAngleZ(){return z;}
    }
}
