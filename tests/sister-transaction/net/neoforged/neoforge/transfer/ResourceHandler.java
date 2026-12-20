package net.neoforged.neoforge.transfer;

import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * 26.2 的库存抽象（测试替身）。签名对齐
 * {@code docs/investigations/WP262_0_EVIDENCE.md} 记录的
 * {@code ResourceHandler#size/getResource/getAmountAsInt/extract/insert}。
 */
public interface ResourceHandler<T> {
    int size();

    T getResource(int slot);

    int getAmountAsInt(int slot);

    int extract(int slot, T resource, int amount, TransactionContext transaction);

    int insert(int slot, T resource, int amount, TransactionContext transaction);
}
