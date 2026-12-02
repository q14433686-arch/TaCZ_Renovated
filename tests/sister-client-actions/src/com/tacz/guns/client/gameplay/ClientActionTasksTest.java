package com.tacz.guns.client.gameplay;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

public final class ClientActionTasksTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        ManualScheduler timer = new ManualScheduler();
        ClientActionTasks tasks = new ClientActionTasks();
        Queue<Runnable> client = new ConcurrentLinkedQueue<>();
        AtomicInteger calls = new AtomicInteger();
        Thread clientThread = Thread.currentThread();
        var first = tasks.start(timer, client::add, 5, 10, () -> {
            check(Thread.currentThread() == clientThread, "step must run on the client thread");
            calls.incrementAndGet();
            return false;
        });
        check(timer.tasks.get(0).initialDelayMs == 5 && timer.tasks.get(0).periodMs == 10, "timer configuration");
        timer.wakeOnWorker();
        timer.wakeOnWorker();
        check(client.size() == 1 && calls.get() == 0, "timer only posts one coalesced wake");
        client.remove().run();
        check(calls.get() == 1 && first.isDone() && !first.isCancelled() && first.get() == null && !tasks.pending(),
                "normal completion stops the timer but preserves successful Future semantics");
        check(!first.cancel(false), "completed task cannot subsequently be cancelled");

        var cancelled = tasks.start(timer, client::add, 0, 10, () -> { calls.incrementAndGet(); return false; });
        timer.wakeAll();
        check(cancelled.cancel(false), "pending task can be cancelled");
        client.remove().run();
        check(calls.get() == 1 && cancelled.isCancelled() && cancelled.isDone() && !tasks.pending(),
                "future cancel invalidates an already queued wake");
        try {
            cancelled.get();
            throw new AssertionError("cancelled get should throw");
        } catch (java.util.concurrent.CancellationException expected) { }

        tasks.start(timer, client::add, 0, 10, () -> { calls.incrementAndGet(); return false; });
        tasks.start(timer, client::add, 0, 10, () -> { calls.incrementAndGet(); return false; });
        timer.wakeAll();
        check(client.size() == 2, "two owners queued");
        tasks.cancelAll();
        while (!client.isEmpty()) client.remove().run();
        check(calls.get() == 1 && !tasks.pending() && timer.liveCount() == 0, "cancelAll invalidates all queued wakes");

        ManualScheduler early = new ManualScheduler();
        early.wakeBeforeAttach = true;
        var earlyResult = tasks.start(early, Runnable::run, 0, 1, () -> false);
        check(earlyResult.isDone() && !earlyResult.isCancelled() && earlyResult.get() == null
                        && early.liveCount() == 0 && !tasks.pending(), "completion before future attachment");

        timer.reject = true;
        try {
            tasks.start(timer, client::add, 0, 1, () -> true);
            throw new AssertionError("schedule rejection was swallowed");
        } catch (RejectedExecutionException expected) {
            check(!tasks.pending(), "schedule rejection cleans up");
        }
        timer.reject = false;
        var rejectedWake = tasks.start(timer, r -> { throw new RejectedExecutionException("client stopped"); }, 0, 1, () -> true);
        try {
            timer.wakeAll();
            throw new AssertionError("client rejection was swallowed");
        } catch (RejectedExecutionException expected) {
            check(!tasks.pending() && timer.liveCount() == 0, "client rejection cleans up");
        }

        check(rejectedWake.isDone() && !rejectedWake.isCancelled(), "rejection is exceptional completion");
        try {
            rejectedWake.get();
            throw new AssertionError("failed task get should throw");
        } catch (java.util.concurrent.ExecutionException expected) {
            check(expected.getCause() instanceof RejectedExecutionException, "original rejection exposed by get");
        }
        var failedStep = tasks.start(timer, client::add, 0, 1, () -> { throw new IllegalStateException("bad callback"); });
        timer.wakeAll();
        try {
            client.remove().run();
            throw new AssertionError("step error was swallowed");
        } catch (IllegalStateException expected) {
            check(!tasks.pending() && timer.liveCount() == 0, "step error cleans up");
        }
        try {
            failedStep.get();
            throw new AssertionError("step error get should throw");
        } catch (java.util.concurrent.ExecutionException expected) {
            check(expected.getCause() instanceof IllegalStateException, "step exception preserved");
        }
        var waiting = tasks.start(timer, client::add, 0, 1, () -> true);
        try {
            waiting.get(0, java.util.concurrent.TimeUnit.MILLISECONDS);
            throw new AssertionError("unfinished get should time out");
        } catch (java.util.concurrent.TimeoutException expected) { }
        waiting.cancel(false);
        System.out.println("ClientActionTasks deterministic queue and cancellation tests passed");
    }
}
