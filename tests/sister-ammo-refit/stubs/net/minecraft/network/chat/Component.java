package net.minecraft.network.chat;
public record Component(String value) { public static Component translatable(String key){return new Component(key);} }
