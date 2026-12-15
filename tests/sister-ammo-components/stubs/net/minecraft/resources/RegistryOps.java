package net.minecraft.resources; import net.minecraft.nbt.NbtOps; import net.minecraft.core.RegistryAccess;
public class RegistryOps<T> { public static <T> RegistryOps<T> create(NbtOps ops,RegistryAccess access){return new RegistryOps<>();} }
