package net.neoforged.neoforgespi.language;
import net.neoforged.neoforgespi.locating.IModFile;
public interface IModInfo {
    String getVersion();
    OwningFile getOwningFile();
    interface OwningFile { IModFile getFile(); }
}
