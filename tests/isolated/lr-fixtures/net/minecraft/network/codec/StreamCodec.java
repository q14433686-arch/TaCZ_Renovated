package net.minecraft.network.codec;
import java.util.function.BiConsumer; import java.util.function.Function;
public interface StreamCodec<B,T> {
 void encode(B buffer,T value);
 T decode(B buffer);
 static <B,T> StreamCodec<B,T> ofMember(BiConsumer<T,B> encoder, Function<B,T> decoder) {
  return new StreamCodec<>() {
   public void encode(B buffer,T value){encoder.accept(value,buffer);}
   public T decode(B buffer){return decoder.apply(buffer);}
  };
 }
}
