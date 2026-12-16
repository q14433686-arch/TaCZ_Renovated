package net.minecraft.resources;
public record Identifier(String value) { public static Identifier fromNamespaceAndPath(String ns,String path){return new Identifier(ns+":"+path);} public static Identifier parse(String id){return new Identifier(id);} }
