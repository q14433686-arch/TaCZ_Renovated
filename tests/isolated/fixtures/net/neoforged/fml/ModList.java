package net.neoforged.fml;
import java.util.Optional;
public class ModList {
 public static ModList get() { return new ModList(); }
 public Optional<Container> getModContainerById(String id) { return Optional.empty(); }
 public static class Container { public Info getModInfo() { return new Info(); } }
 public static class Info { public Object getVersion() { return "1.2.0"; } }
}
