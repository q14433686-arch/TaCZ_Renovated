package net.neoforged.neoforge.common;

/** Typed defaults only: this does not implement NeoForge's config validation or storage. */
public class ModConfigSpec {
    public static class ConfigValue<T> {
        private final T value;
        public ConfigValue(T value) { this.value = value; }
        public T getDefault() { return value; }
        public T get() { return value; }
    }
    public static class BooleanValue extends ConfigValue<Boolean> { public BooleanValue(boolean v) { super(v); } }
    public static class IntValue extends ConfigValue<Integer> { public IntValue(int v) { super(v); } }
    public static class DoubleValue extends ConfigValue<Double> { public DoubleValue(double v) { super(v); } }
    public static class EnumValue<E extends Enum<E>> extends ConfigValue<E> { public EnumValue(E v) { super(v); } }
    public static class Builder {
        public Builder comment(String... ignored) { return this; }
        public Builder push(String ignored) { return this; }
        public Builder pop() { return this; }
        public BooleanValue define(String key, boolean value) { return new BooleanValue(value); }
        public IntValue defineInRange(String key, int value, int min, int max) { return new IntValue(value); }
        public DoubleValue defineInRange(String key, double value, double min, double max) { return new DoubleValue(value); }
        public <E extends Enum<E>> EnumValue<E> defineEnum(String key, E value) { return new EnumValue<>(value); }
    }
}
