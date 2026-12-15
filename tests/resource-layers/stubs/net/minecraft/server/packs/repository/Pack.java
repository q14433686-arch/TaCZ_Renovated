package net.minecraft.server.packs.repository;
import net.minecraft.server.packs.*;
public final class Pack {
    public interface ResourcesSupplier {
        PackResources openPrimary(PackLocationInfo info);
        PackResources openFull(PackLocationInfo info, Metadata metadata);
    }
    public static class Metadata {}
    public enum Position { BOTTOM }
    public static Pack readMetaAndCreate(PackLocationInfo info, ResourcesSupplier supplier, PackType type, PackSelectionConfig config) {
        try (PackResources probe = supplier.openPrimary(info)) { return new Pack(); }
    }
}
