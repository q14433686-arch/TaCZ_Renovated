package org.joml;
/** Deliberately simple value object: tests check control flow, not real quaternion math. */
public class Quaternionf {
    private float x,y,z,w;
    public Quaternionf(){this(0,0,0,1);}
    public Quaternionf(float x,float y,float z,float w){set(x,y,z,w);}
    public Quaternionf set(float x,float y,float z,float w){this.x=x;this.y=y;this.z=z;this.w=w;return this;}
    public float x(){return x;} public float y(){return y;} public float z(){return z;} public float w(){return w;}
}
