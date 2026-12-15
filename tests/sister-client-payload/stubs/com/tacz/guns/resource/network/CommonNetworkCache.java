package com.tacz.guns.resource.network;
import java.util.Map;
import net.minecraft.resources.Identifier;
public class CommonNetworkCache {
 public static final CommonNetworkCache INSTANCE = new CommonNetworkCache();
 public Map<DataType,Map<Identifier,String>> cache = Map.of();
 public void fromNetwork(Map<DataType,Map<Identifier,String>> value) { cache = value; }
 public void clear() { cache = Map.of(); }
}
