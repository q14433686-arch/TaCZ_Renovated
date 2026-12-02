package testservice;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigSource;
import org.spongepowered.asm.service.MixinService;

import java.util.Arrays;

/** Applies the real Mixin to an exact-descriptor mock; not a Minecraft/FML integration test. */
public final class SessionTransformTest {
    private static final String TARGET = "net.minecraft.client.Minecraft";
    private static final String HOOK = "com.tacz.guns.client.event.ClientGunTimeLifecycle";
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static byte[] bytes(String name) throws Exception {
        try (var in = SessionTransformTest.class.getClassLoader().getResourceAsStream(name.replace('.', '/') + ".class")) {
            if (in == null) throw new AssertionError("missing fixture " + name);
            return in.readAllBytes();
        }
    }
    private static final class Loader extends ClassLoader {
        private final byte[] target, hook;
        Loader(byte[] target, byte[] hook) { super(SessionTransformTest.class.getClassLoader()); this.target = target; this.hook = hook; }
        @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                if (name.equals(TARGET) || name.equals(HOOK)) {
                    Class<?> loaded = findLoadedClass(name);
                    if (loaded == null) {
                        byte[] source = name.equals(TARGET) ? target : hook;
                        loaded = defineClass(name, source, 0, source.length);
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
        Mixins.addConfiguration("session-test.mixins.json", (IMixinConfigSource) null);
        byte[] raw = bytes(TARGET);
        byte[] transformed = ((TestService) MixinService.getService()).transformer().transformClassBytes(TARGET, TARGET, raw);
        check(!Arrays.equals(raw, transformed), "Mixin did not transform target");
        Loader loader = new Loader(transformed, bytes(HOOK));
        Class<?> target = loader.loadClass(TARGET);
        Class<?> hook = loader.loadClass(HOOK);
        Object a = target.getConstructor().newInstance();
        target.getMethod("disconnect", Screen.class, boolean.class, boolean.class).invoke(a, new Screen(), false, true);
        check(target.getField("stage").getInt(a) == 2, "disconnect target completed");
        Object b = target.getConstructor().newInstance();
        target.getMethod("clearClientLevel", Screen.class).invoke(b, new Screen());
        check(target.getField("stage").getInt(b) == 3 && hook.getField("calls").getInt(null) == 2,
                "both teardown paths invoke the lifecycle before target logic");
        System.out.println("Minecraft teardown Mixin transformation test passed against a mock target");
    }
}
