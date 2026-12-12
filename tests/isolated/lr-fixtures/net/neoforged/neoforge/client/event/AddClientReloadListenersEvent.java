package net.neoforged.neoforge.client.event;
import java.util.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
public class AddClientReloadListenersEvent {
 public record Edge(Identifier first,Identifier second) {}
 public final Map<Identifier,PreparableReloadListener> registry = new LinkedHashMap<>();
 public final Set<Edge> edges = new HashSet<>();
 public void addListener(Identifier id,PreparableReloadListener listener) {
  if (registry.putIfAbsent(id,listener)!=null) throw new IllegalArgumentException("duplicate: "+id);
 }
 public void addDependency(Identifier first,Identifier second) {
  if (!registry.containsKey(first)||!registry.containsKey(second)) throw new IllegalArgumentException("unknown reload listener");
  edges.add(new Edge(first,second));
 }
}
