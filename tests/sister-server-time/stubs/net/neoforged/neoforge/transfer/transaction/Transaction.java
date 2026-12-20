package net.neoforged.neoforge.transfer.transaction;

import java.util.ArrayList;
import java.util.List;

/**
 * 测试替身：{@code Transaction#openRoot()} 只有 {@code commit()} 才应用整笔变更，
 * 未提交即关闭（try-with-resources 正常退出）等同回滚 —— 与生产证据记录一致。
 */
public class Transaction implements TransactionContext, AutoCloseable {
    private final List<Runnable> staged = new ArrayList<>();
    private boolean committed;
    private boolean closed;

    protected Transaction() { }

    public static Transaction openRoot() {
        return new Transaction();
    }

    // Minimal signatures for the server-action doubles. Real nesting and rollback are
    // separately exercised by sisterTransactionTest with the actual NeoForge dependency.
    public static TransactionContext getCurrentOpenedTransaction() { return null; }
    public static Transaction open(TransactionContext parent) { return new Transaction(); }

    @Override
    public void stage(Runnable change) {
        if (closed) {
            throw new IllegalStateException("transaction already closed");
        }
        staged.add(change);
    }

    public void commit() {
        if (closed) {
            throw new IllegalStateException("transaction already closed");
        }
        // 先标记再应用：变更里的代码若再开事务也不会落回本事务。
        closed = true;
        for (Runnable change : staged) {
            change.run();
        }
        staged.clear();
    }

    @Override
    public void close() {
        // 未提交：什么都不应用，暂存项直接丢弃。
        closed = true;
        staged.clear();
    }

    /** 测试用：尚未提交的变更条数。 */
    public int stagedCount() {
        return staged.size();
    }
}
