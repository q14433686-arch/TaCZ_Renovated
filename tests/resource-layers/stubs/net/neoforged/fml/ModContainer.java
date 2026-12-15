package net.neoforged.fml;
import net.neoforged.neoforgespi.language.IModInfo;
public final class ModContainer {
    private final IModInfo info;
    public ModContainer(IModInfo info) { this.info = info; }
    public IModInfo getModInfo() { return info; }
}
