package net.neoforged.fml;
public class ModList {
    public static boolean loaded;
    public static boolean irisLoaded;
    private static final ModList INSTANCE = new ModList();
    public static ModList get() { return INSTANCE; }
    public boolean isLoaded(String id) {
        return switch (id) {
            case "yes_steve_model" -> loaded;
            case "iris" -> irisLoaded;
            default -> false;
        };
    }
}
