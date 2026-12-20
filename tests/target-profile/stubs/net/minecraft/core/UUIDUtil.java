package net.minecraft.core;

import java.util.UUID;

public final class UUIDUtil {
    public static UUID uuidFromIntArray(int[] array) {
        return new UUID((long) array[0] << 32 | (array[1] & 0xffffffffL), (long) array[2] << 32 | (array[3] & 0xffffffffL));
    }
}
