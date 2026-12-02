package net.minecraft.network.codec;
import java.util.Map;
import java.util.function.Supplier;
import com.mojang.serialization.Codec;
import net.minecraft.network.FriendlyByteBuf;
public class ByteBufCodecs {
 public static final StreamCodec<FriendlyByteBuf,String> STRING_UTF8 = new StreamCodec<>() {};
 public static <T> StreamCodec<FriendlyByteBuf,T> fromCodec(Codec<T> codec) { return new StreamCodec<>() {}; }
 public static <K,V,M extends Map<K,V>> StreamCodec<FriendlyByteBuf,M> map(
         Supplier<M> supplier, StreamCodec<FriendlyByteBuf,K> key, StreamCodec<FriendlyByteBuf,V> value) { return new StreamCodec<>() {}; }
}
