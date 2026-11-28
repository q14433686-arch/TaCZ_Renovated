package com.mojang.serialization;
import net.minecraft.nbt.Tag; import net.minecraft.resources.RegistryOps;
public class Codec<T> { public DataResult<Tag> encodeStart(RegistryOps<Tag> ops,T value){return new DataResult<>();} public DataResult<T> parse(RegistryOps<Tag> ops,Tag value){return new DataResult<>();} }
