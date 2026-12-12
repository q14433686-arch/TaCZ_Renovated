package com.mojang.blaze3d.vertex;
import java.util.*;
public class VertexConsumer {
    public static class Vertex { public float x,y,z,nx,ny,nz,u,v; public int light,overlay; }
    public final List<Vertex> vertices = new ArrayList<>(); private Vertex current;
    public VertexConsumer addVertex(float x,float y,float z){current=new Vertex();current.x=x;current.y=y;current.z=z;vertices.add(current);return this;}
    public VertexConsumer setColor(float r,float g,float b,float a){return this;}
    public VertexConsumer setUv(float u,float v){current.u=u;current.v=v;return this;}
    public VertexConsumer setOverlay(int overlay){current.overlay=overlay;return this;}
    public VertexConsumer setLight(int light){current.light=light;return this;}
    public VertexConsumer setNormal(float x,float y,float z){current.nx=x;current.ny=y;current.nz=z;return this;}
}
