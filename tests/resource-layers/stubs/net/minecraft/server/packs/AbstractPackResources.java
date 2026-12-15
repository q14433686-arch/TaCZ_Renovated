package net.minecraft.server.packs;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import java.io.IOException;
public abstract class AbstractPackResources implements PackResources {
    private final PackLocationInfo info;
    protected AbstractPackResources(PackLocationInfo info) { this.info = info; }
    public PackLocationInfo location() { return info; }
    public <T> T getMetadataSection(MetadataSectionType<T> type) throws IOException { return null; }
}
