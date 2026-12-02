package com.tacz.guns.client.event;
import net.minecraft.client.Minecraft;
/** Child-loaded with the transformed target so the injection receives its own target type. */
public class ClientGunTimeLifecycle {
    public static int calls;
    public static void onWorldCleared(Minecraft client) {
        if (client.stage != 0) throw new AssertionError("teardown hook was not first");
        calls++;
        client.stage = 1;
    }
}
