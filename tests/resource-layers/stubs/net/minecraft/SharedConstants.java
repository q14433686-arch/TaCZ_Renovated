package net.minecraft;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackFormat;
public final class SharedConstants {
    public static Version getCurrentVersion() { return new Version(); }
    public static final class Version {
        public String name() { return "1.21.11"; }
        public PackFormat packVersion(PackType type) { return new PackFormat(); }
    }
}
