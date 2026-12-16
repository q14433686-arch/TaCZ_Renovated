package net.neoforged.neoforge.common;
import java.util.*;
public class ModConfigSpec {
    public static class BooleanValue {
        public boolean value, fail; public BooleanValue(boolean value){this.value=value;}
        public Boolean get(){if(fail)throw new IllegalStateException("fixture unavailable");return value;}
        public void set(Boolean value){this.value=value;}
    }
    public static class IntValue { private int value; public IntValue(int v){value=v;} public Integer get(){return value;} public void set(Integer v){value=v;} }
    public static class DoubleValue { private double value; public DoubleValue(double v){value=v;} public Double get(){return value;} }
    public static class Builder {
        public final Map<String,BooleanValue> booleans=new HashMap<>();
        public Builder push(String name){return this;} public Builder pop(){return this;} public Builder comment(String... text){return this;}
        public BooleanValue define(String key, boolean value){var result=new BooleanValue(value);booleans.put(key,result);return result;}
        public IntValue defineInRange(String key,int value,int min,int max){return new IntValue(value);}
        public DoubleValue defineInRange(String key,double value,double min,double max){return new DoubleValue(value);}
    }
}
