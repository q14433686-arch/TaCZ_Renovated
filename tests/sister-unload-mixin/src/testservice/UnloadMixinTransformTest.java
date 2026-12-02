package testservice;

import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigSource;
import org.spongepowered.asm.service.MixinService;

import java.util.Arrays;

/** Applies the production LocalPlayer Mixin to a mock subclass whose parent already has unloadAmmo. */
public final class UnloadMixinTransformTest {
    private static final String TARGET = "net.minecraft.client.player.LocalPlayer";
    private static final String CLIENT_OPERATOR = "com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator";
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static byte[] bytes(String name) throws Exception {
        try (var in = UnloadMixinTransformTest.class.getClassLoader().getResourceAsStream(name.replace('.', '/') + ".class")) {
            if (in == null) throw new AssertionError("missing fixture " + name);
            return in.readAllBytes();
        }
    }
    private static final class Loader extends ClassLoader {
        private final byte[] target;
        Loader(byte[] target) { super(UnloadMixinTransformTest.class.getClassLoader()); this.target = target; }
        @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                if (name.equals(TARGET) || name.equals(CLIENT_OPERATOR) || name.startsWith("com.tacz.guns.client.gameplay.")) {
                    Class<?> loaded = findLoadedClass(name);
                    if (loaded == null) {
                        try {
                            byte[] source = name.equals(TARGET) ? target : bytes(name);
                            loaded = defineClass(name, source, 0, source.length);
                        } catch (Exception e) { throw new ClassNotFoundException(name, e); }
                    }
                    if (resolve) resolveClass(loaded);
                    return loaded;
                }
                return super.loadClass(name, resolve);
            }
        }
    }
    public static void main(String[] args) throws Exception {
        MixinBootstrap.init();
        Mixins.addConfiguration("unload-test.mixins.json", (IMixinConfigSource) null);
        byte[] raw = bytes(TARGET);
        byte[] transformed = ((TestService) MixinService.getService()).transformer().transformClassBytes(TARGET, TARGET, raw);
        check(!Arrays.equals(raw, transformed), "production Mixin did not transform target");
        Loader loader = new Loader(transformed);
        Class<?> target = loader.loadClass(TARGET);
        Class<?> clientOperator = loader.loadClass(CLIENT_OPERATOR);
        Object player = target.getConstructor().newInstance();
        check(clientOperator.isInstance(player), "transformed player has client operator interface");
        clientOperator.getMethod("unloadAmmo").invoke(player);
        check(target.getField("clientUnloads").getInt(player) == 1, "client operator dispatches to client action");
        check(target.getField("commonUnloads").getInt(player) == 0, "inherited common operator does not intercept client action");
        target.getMethod("tick").invoke(player);
        Object data = clientOperator.getMethod("getDataHolder").invoke(player);
        check(data.getClass().getField("lockTicks").getInt(data) == 1, "tick injection reaches timer");
        data.getClass().getField("autoReloadSuppressed").setBoolean(data, true);
        target.getMethod("respawn").invoke(player);
        check(data.getClass().getField("resets").getInt(data) == 1
                && !data.getClass().getField("autoReloadSuppressed").getBoolean(data)
                && target.getField("draws").getInt(player) == 1, "respawn injection resets and draws");
        System.out.println("Production LocalPlayer unload Mixin transformed a mock inherited operator and dispatched correctly");
    }
}
