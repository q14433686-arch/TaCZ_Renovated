package net.neoforged.fml.loading;
import java.nio.file.Path;
public enum FMLPaths { GAMEDIR; public Path get() { return Path.of(System.getProperty("java.io.tmpdir")); } }
