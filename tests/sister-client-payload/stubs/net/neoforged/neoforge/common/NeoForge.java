package net.neoforged.neoforge.common;
public class NeoForge { public static final Bus EVENT_BUS = new Bus(); public static class Bus {
 public final java.util.List<Object> posted = new java.util.ArrayList<>();
 public void post(Object event) { posted.add(event); }
} }
