package net.minecraft.client;

/** 夹具替身：只保留生产代码读到的 {@code operatorItemsTab()}。 */
public class Options {
    public OptionInstance<Boolean> operatorItemsTab() { return new OptionInstance<>(false); }
}
