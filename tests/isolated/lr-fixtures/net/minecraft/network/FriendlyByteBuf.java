package net.minecraft.network;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
/** A typed token stream, not Netty or the real byte-level wire format. */
public class FriendlyByteBuf {
 private final List<Object> values=new ArrayList<>(); private int readIndex;
 public Identifier readIdentifier(){return (Identifier)values.get(readIndex++);}
 public String readUtf(){return (String)values.get(readIndex++);}
 public int readVarInt(){return (Integer)values.get(readIndex++);}
 public double readDouble(){return (Double)values.get(readIndex++);}
 public float readFloat(){return (Float)values.get(readIndex++);}
 public <T extends Enum<T>> T readEnum(Class<T> type){return type.cast(values.get(readIndex++));}
 public void writeIdentifier(Identifier id){values.add(id);}
 public void writeUtf(String text){values.add(text);}
 public void writeVarInt(int value){values.add(value);}
 public void writeDouble(double value){values.add(value);}
 public void writeFloat(float value){values.add(value);}
 public void writeEnum(Enum<?> value){values.add(value);}
}
