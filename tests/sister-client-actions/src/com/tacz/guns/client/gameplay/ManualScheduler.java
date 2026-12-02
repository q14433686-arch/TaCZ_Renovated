package com.tacz.guns.client.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.Callable;
import java.util.concurrent.Delayed;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/** No elapsed time or sleeps: the test explicitly wakes each live timer. */
final class ManualScheduler extends AbstractExecutorService implements ScheduledExecutorService {
    final List<Entry> tasks = new ArrayList<>();
    boolean shutdown;
    boolean wakeBeforeAttach;
    boolean reject;

    @Override
    public ScheduledFuture<?> scheduleWithFixedDelay(Runnable command, long initialDelay, long delay, TimeUnit unit) {
        if (reject) throw new java.util.concurrent.RejectedExecutionException("test");
        Entry entry = new Entry(command, unit.toMillis(initialDelay), unit.toMillis(delay));
        tasks.add(entry);
        if (wakeBeforeAttach) command.run();
        return entry;
    }

    void wakeAll() {
        for (Entry entry : List.copyOf(tasks)) {
            if (!entry.cancelled) entry.command.run();
        }
    }

    void wakeOnWorker() throws InterruptedException {
        Thread worker = new Thread(this::wakeAll, "fake-timer");
        worker.start();
        worker.join();
    }

    int liveCount() {
        return (int) tasks.stream().filter(entry -> !entry.cancelled).count();
    }

    @Override public void shutdown() { shutdown = true; }
    @Override public List<Runnable> shutdownNow() { shutdown = true; return List.of(); }
    @Override public boolean isShutdown() { return shutdown; }
    @Override public boolean isTerminated() { return shutdown; }
    @Override public boolean awaitTermination(long timeout, TimeUnit unit) { return shutdown; }
    @Override public void execute(Runnable command) { command.run(); }
    @Override public ScheduledFuture<?> schedule(Runnable command, long delay, TimeUnit unit) { throw new UnsupportedOperationException(); }
    @Override public <V> ScheduledFuture<V> schedule(Callable<V> callable, long delay, TimeUnit unit) { throw new UnsupportedOperationException(); }
    @Override public ScheduledFuture<?> scheduleAtFixedRate(Runnable command, long initialDelay, long period, TimeUnit unit) { throw new UnsupportedOperationException(); }

    static final class Entry implements ScheduledFuture<Object> {
        final Runnable command;
        final long initialDelayMs;
        final long periodMs;
        boolean cancelled;
        Entry(Runnable command, long initialDelayMs, long periodMs) {
            this.command = command;
            this.initialDelayMs = initialDelayMs;
            this.periodMs = periodMs;
        }
        @Override public boolean cancel(boolean interrupt) { boolean changed = !cancelled; cancelled = true; return changed; }
        @Override public boolean isCancelled() { return cancelled; }
        @Override public boolean isDone() { return cancelled; }
        @Override public Object get() { return null; }
        @Override public Object get(long timeout, TimeUnit unit) { return null; }
        @Override public long getDelay(TimeUnit unit) { return unit.convert(initialDelayMs, TimeUnit.MILLISECONDS); }
        @Override public int compareTo(Delayed other) { return Long.compare(getDelay(TimeUnit.NANOSECONDS), other.getDelay(TimeUnit.NANOSECONDS)); }
    }
}
