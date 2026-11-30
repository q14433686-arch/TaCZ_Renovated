package net.minecraft.network.codec;
import com.mojang.serialization.Codec; import net.minecraft.network.RegistryFriendlyByteBuf;
public class ByteBufCodecs { public static final StreamCodec<RegistryFriendlyByteBuf,Integer> INT=new StreamCodec<>(){};
 public static final StreamCodec<RegistryFriendlyByteBuf,Integer> VAR_INT=new StreamCodec<>(){};
 public static <T> StreamCodec<RegistryFriendlyByteBuf,T> fromCodec(Codec<T> codec){return new StreamCodec<>(){};} }
