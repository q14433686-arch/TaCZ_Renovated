package net.neoforged.fml;
public final class ModList {
    private static final ModList INSTANCE = new ModList();
    public static boolean present;
    public static ModList get() { return INSTANCE; }
    public boolean isLoaded(String id) { return present && "controllable".equals(id); }
}
