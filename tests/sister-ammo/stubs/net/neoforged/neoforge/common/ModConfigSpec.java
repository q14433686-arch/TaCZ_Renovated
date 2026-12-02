package net.neoforged.neoforge.common;
import java.util.function.Predicate;
public final class ModConfigSpec {
    public static class ConfigValue<T> {
        private T value;
        private final Predicate<Object> validator;
        public int saves;
        public ConfigValue(T value, Predicate<Object> validator) { this.value = value; this.validator = validator; }
        public T get() { return value; }
        public void set(T value) { if (!validator.test(value)) throw new IllegalArgumentException("invalid"); this.value = value; }
        public void save() { saves++; }
    }
    public static final class BooleanValue extends ConfigValue<Boolean> { BooleanValue(boolean v) { super(v, x -> x instanceof Boolean); } }
    public static final class IntValue extends ConfigValue<Integer> { IntValue(int v) { super(v, x -> x instanceof Integer); } }
    public static final class DoubleValue extends ConfigValue<Double> { DoubleValue(double v) { super(v, x -> x instanceof Double); } }
    public static final class Builder {
        public Builder push(String s) { return this; }
        public Builder pop() { return this; }
        public Builder comment(String s) { return this; }
        public BooleanValue define(String s, boolean v) { return new BooleanValue(v); }
        public <T> ConfigValue<T> define(String s, T v, Predicate<Object> p) { return new ConfigValue<>(v, p); }
        public IntValue defineInRange(String s, int v, int min, int max) { return new IntValue(v); }
        public DoubleValue defineInRange(String s, double v, double min, double max) { return new DoubleValue(v); }
    }
}
