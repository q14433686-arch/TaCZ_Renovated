package org.lwjgl.opengl;

/** Configurable stand-in for LWJGL's thread-local capabilities lookup. */
public final class GL {
    public static boolean present;
    public static boolean throwOnLookup;
    public static boolean alternate;
    private static final GLCapabilities CAPABILITIES = new GLCapabilities();
    private static final GLCapabilities ALTERNATE = new GLCapabilities();
    public static GLCapabilities getCapabilities() {
        if (throwOnLookup) throw new IllegalStateException("No GLCapabilities instance set for the current thread");
        return present ? (alternate ? ALTERNATE : CAPABILITIES) : null;
    }
}
