package org.lwjgl.opengl;

/** In-memory state; every would-be native call is counted. */
public final class GL11 {
    public static final int GL_POLYGON_OFFSET_FILL = 0x8037;
    public static final int GL_POLYGON_OFFSET_FACTOR = 0x8038;
    public static final int GL_POLYGON_OFFSET_UNITS = 0x2A00;
    public static boolean enabled;
    public static float factor, units;
    public static int calls;
    public static boolean glIsEnabled(int capability) { calls++; return enabled; }
    public static float glGetFloat(int name) { calls++; return name == GL_POLYGON_OFFSET_FACTOR ? factor : units; }
    public static void glEnable(int capability) { calls++; enabled = true; }
    public static void glDisable(int capability) { calls++; enabled = false; }
    public static void glPolygonOffset(float f, float u) { calls++; factor = f; units = u; }
}
