package cn.sh1rocu.tacz.compat.meshloader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import java.util.function.BiConsumer;
public final class TaczMeshyIntegration { public static void registerReloadListener(BiConsumer<Identifier,PreparableReloadListener> register) {} }
