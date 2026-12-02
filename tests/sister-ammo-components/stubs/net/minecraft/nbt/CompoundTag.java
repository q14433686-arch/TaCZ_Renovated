package net.minecraft.nbt; import java.util.HashMap; import java.util.Map;
public class CompoundTag extends Tag {
 private final Map<String,Object> values=new HashMap<>();
 public CompoundTag copy(){CompoundTag c=new CompoundTag();c.values.putAll(values);return c;}
 public boolean isEmpty(){return values.isEmpty();} public boolean contains(String k){return values.containsKey(k);}
 public String getStringOr(String k,String fallback){return values.get(k) instanceof String s?s:fallback;}
 public int getIntOr(String k,int fallback){return values.get(k) instanceof Integer i?i:fallback;}
 public boolean getBooleanOr(String k,boolean fallback){return values.get(k) instanceof Boolean b?b:fallback;}
 public void putString(String k,String v){values.put(k,v);} public void putInt(String k,int v){values.put(k,v);}
 public void putBoolean(String k,boolean v){values.put(k,v);} public void remove(String k){values.remove(k);}
 @Override public boolean equals(Object other){return other instanceof CompoundTag c && values.equals(c.values);}
 @Override public int hashCode(){return values.hashCode();}
}
