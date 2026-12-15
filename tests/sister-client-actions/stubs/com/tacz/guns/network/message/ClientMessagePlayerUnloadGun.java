package com.tacz.guns.network.message;
import net.minecraft.resources.Identifier;
public class ClientMessagePlayerUnloadGun {
 public static final Object TYPE=new Object(); public final int slot; public final Identifier gunId;
 public ClientMessagePlayerUnloadGun(int slot, Identifier gunId){this.slot=slot;this.gunId=gunId;}
}
