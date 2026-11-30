package com.tacz.guns.client.resource;
import java.util.*; import net.minecraft.resources.Identifier;
public class GunDisplayInstance { public final Map<String,Identifier> sounds=new HashMap<>(); public Identifier getSounds(String name){return sounds.get(name);} }
