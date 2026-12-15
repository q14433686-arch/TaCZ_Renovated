package net.minecraft.resources; public record Identifier(String value) { public static Identifier fromNamespaceAndPath(String a,String b){return new Identifier(a+":"+b);} }
