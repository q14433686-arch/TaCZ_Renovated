package net.neoforged.fml;
public final class ModList {
    public static boolean irisLoaded = true;
    private static final ModList INSTANCE = new ModList();
    public static ModList get() { return INSTANCE; }
    public boolean isLoaded(String id) { return irisLoaded && "iris".equals(id); }
}
