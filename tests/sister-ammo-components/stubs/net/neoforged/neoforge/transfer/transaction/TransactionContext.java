package net.neoforged.neoforge.transfer.transaction;

/** 事务句柄的只读面：{@code ResourceHandler#extract/insert} 的最后一个参数。 */
public interface TransactionContext {
    /** 登记一条「只有提交才生效」的变更；未提交关闭时按后进先出撤销。 */
    void stage(Runnable change);
}
