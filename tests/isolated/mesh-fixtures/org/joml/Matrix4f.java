package org.joml;
/** Identity rotation plus translation, not a JOML implementation. */
public class Matrix4f {
    private float x,y,z;
    public Matrix4f() {} public Matrix4f(Matrix4f other) { set(other); }
    public Matrix4f set(Matrix4f other) { x=other.x; y=other.y; z=other.z; return this; }
    public void translate(float a,float b,float c) { x+=a; y+=b; z+=c; }
    public float m00(){return 1;} public float m01(){return 0;} public float m02(){return 0;}
    public float m10(){return 0;} public float m11(){return 1;} public float m12(){return 0;}
    public float m20(){return 0;} public float m21(){return 0;} public float m22(){return 1;}
    public float m30(){return x;} public float m31(){return y;} public float m32(){return z;}
}
