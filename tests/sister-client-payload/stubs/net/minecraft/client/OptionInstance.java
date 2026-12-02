package net.minecraft.client;

/** 夹具替身：{@code Options#operatorItemsTab()} 返回的可取值。 */
public class OptionInstance<T> {
    private final T value;
    public OptionInstance(T value) { this.value = value; }
    public T get() { return value; }
}
