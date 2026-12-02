package net.minecraft.network.chat;
public record Component(String key) { public static Component translatable(String key){return new Component(key);} }
