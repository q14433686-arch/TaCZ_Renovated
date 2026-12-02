package net.neoforged.fml;
import java.util.*;
import net.neoforged.neoforgespi.language.IModInfo;
public final class ModList {
    private static final ModList INSTANCE = new ModList();
    private final Map<String, ModContainer> mods = new HashMap<>();
    public static ModList get() { return INSTANCE; }
    public Optional<ModContainer> getModContainerById(String id) { return Optional.ofNullable(mods.get(id)); }
    public void setVersion(String id, String version) {
        mods.put(id, new ModContainer(new IModInfo() {
            public String getVersion() { return version; }
            public OwningFile getOwningFile() { return () -> null; }
        }));
    }
}
