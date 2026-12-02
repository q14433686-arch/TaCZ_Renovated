package net.neoforged.neoforge.transfer;

import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** {@code EmptyResourceHandler#instance()}：0 槽、永远取不出东西。 */
public final class EmptyResourceHandler<T> implements ResourceHandler<T> {
    private static final EmptyResourceHandler<?> INSTANCE = new EmptyResourceHandler<>();

    private EmptyResourceHandler() { }

    @SuppressWarnings("unchecked")
    public static <T> EmptyResourceHandler<T> instance() {
        return (EmptyResourceHandler<T>) INSTANCE;
    }

    @Override public int size() { return 0; }
    @Override public T getResource(int slot) { throw new IndexOutOfBoundsException("empty handler has no slot " + slot); }
    @Override public int getAmountAsInt(int slot) { return 0; }
    @Override public int extract(int slot, T resource, int amount, TransactionContext transaction) { return 0; }
    @Override public int insert(int slot, T resource, int amount, TransactionContext transaction) { return 0; }
}
