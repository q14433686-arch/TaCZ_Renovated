package net.minecraft.client.multiplayer;

import net.minecraft.world.level.Level;

public class ClientLevel extends Level {
    public ClientLevel() { super(true); }
    public Object registryAccess() { return "registries"; }
}
