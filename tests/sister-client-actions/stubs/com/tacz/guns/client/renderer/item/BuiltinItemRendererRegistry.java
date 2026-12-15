package com.tacz.guns.client.renderer.item;
public class BuiltinItemRendererRegistry {
    public static final BuiltinItemRendererRegistry INSTANCE = new BuiltinItemRendererRegistry();
    public Object renderer;
    public Object get(Object item) { return renderer; }
}
