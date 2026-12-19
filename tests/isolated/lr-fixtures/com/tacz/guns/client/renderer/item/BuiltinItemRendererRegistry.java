package com.tacz.guns.client.renderer.item;
import java.util.IdentityHashMap;
import java.util.Map;
public final class BuiltinItemRendererRegistry {
 public static final BuiltinItemRendererRegistry INSTANCE=new BuiltinItemRendererRegistry();
 public final Map<Object,Object> renderers=new IdentityHashMap<>();
 public Object get(Object item){return renderers.get(item);}
}
