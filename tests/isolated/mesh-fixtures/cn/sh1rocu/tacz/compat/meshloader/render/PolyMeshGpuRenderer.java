package cn.sh1rocu.tacz.compat.meshloader.render;
import cn.sh1rocu.tacz.compat.meshloader.core.PolyMesh; import java.util.*;
/** Tracks VBO decisions without allocating a real buffer. */
public final class PolyMeshGpuRenderer {
    public static int generation, reserve=99; public static boolean fail;
    public static final List<BakedBone> made=new ArrayList<>(), deferred=new ArrayList<>();
    public static class BakedBone { public final int light; public boolean closed; public BakedBone(int light){this.light=light;} public void close(){closed=true;} }
    public static int getBakeGeneration(){return generation;}
    public static int quantizeLight(int light){int b=(light>>4)&15,s=(light>>>20)&15;return ((b/4)*4)<<4|((s/4)*4)<<20;}
    public static boolean tryReserveBake(){if(reserve<=0)return false;reserve--;return true;}
    public static BakedBone bakeBone(List<PolyMesh> meshes,int light){if(fail)return null;var bone=new BakedBone(light);made.add(bone);return bone;}
    public static void releaseDeferred(BakedBone bone){if(bone!=null)deferred.add(bone);}
    public static void flush(){deferred.forEach(BakedBone::close);deferred.clear();}
    public static void reset(){generation=0;reserve=99;fail=false;made.clear();deferred.clear();}
}
