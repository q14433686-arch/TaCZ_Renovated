package com.tacz.guns.network;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Dedicated-safe reflection bridge. Class.forName keeps client types out of
 * this class's constant pool so Dist cleaner / dedicated classpath cannot
 * throw NoClassDefFoundError: LocalPlayer at payload registration.
 */
public final class ClientPacketBridge {
    private ClientPacketBridge() {
    }

    public static void invoke(String method, Class<?>[] types, Object... args) {
        if (FMLEnvironment.getDist() != Dist.CLIENT) return;
        try {
            Class<?> handlers = Class.forName("com.tacz.guns.client.network.ClientPacketHandlers");
            handlers.getMethod(method, types).invoke(null, args);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
