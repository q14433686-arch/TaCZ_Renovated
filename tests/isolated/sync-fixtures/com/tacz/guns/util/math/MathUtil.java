package com.tacz.guns.util.math;
import org.joml.Quaternionf;
/** Artificial reversible arithmetic, not JOML's actual quaternion transform. */
public class MathUtil {
    public static float[] toEulerAngles(float[] q){return new float[]{q[0]*2,q[1]*2,q[2]*2};}
    public static float[] toQuaternion(float x,float y,float z){return new float[]{x,y,z,1};}
    public static Quaternionf toQuaternion(float[] a){return new Quaternionf(a[0],a[1],a[2],a[3]);}
    public static void toQuaternion(float x,float y,float z,Quaternionf out){out.set(x,y,z,1);}
    public static void blendQuaternion(Quaternionf a,Quaternionf b){a.set(a.x()+b.x(),a.y()+b.y(),a.z()+b.z(),a.w()+b.w());}
}
