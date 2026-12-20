package net.minecraft.util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class Util {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "target-profile-test-io");
        t.setDaemon(true);
        return t;
    });
    public static ExecutorService nonCriticalIoPool() { return IO; }
}
