package net.minecraft.resources; public record Identifier(String value) { public static Identifier parse(String s){return new Identifier(s);} public String toString(){return value;} }
