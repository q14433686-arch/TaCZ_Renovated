package net.minecraft.resources;
public record FileToIdConverter(String dir,String extension) { public Identifier idToFile(Identifier id){return Identifier.fromNamespaceAndPath(id.namespace(),dir+"/"+id.path()+extension);} }
