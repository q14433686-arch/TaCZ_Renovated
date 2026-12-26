package com.tacz.guns.client.gameplay;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class ClientActionTasksTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static Runnable take(BlockingQueue<Runnable> client) throws InterruptedException {
        var queued = client.poll(5, TimeUnit.SECONDS);
        if (queued == null) throw new AssertionError("timer failed to signal client");
        return queued;
    }

    public static void main(String[] args) throws Exception {
        var owner = Thread.currentThread();
        var tasks = new ClientActionTasks();
        var client = new LinkedBlockingQueue<Runnable>();
        int[] calls = {0};
        long[] now = {99};
        try (var timer = Executors.newSingleThreadScheduledExecutor()) {
            var future = tasks.start(timer, client::add, 0, 10000, () -> {
                check(Thread.currentThread() == owner, "shot off client thread");
                if (now[0] < 100) return true;
                calls[0]++;
                return false;
            });
            var stale = take(client);
            tasks.pollSingleShot();
            client.remove().run();
            check(tasks.pending() && calls[0] == 0, "frame fired before deadline");
            now[0] = 100;
            tasks.pollSingleShot();
            client.remove().run();
            check(calls[0] == 1 && future.isCancelled() && !tasks.pending(), "missed due shot");
            stale.run();
            tasks.pollSingleShot();
            check(calls[0] == 1 && client.isEmpty(), "queued wake duplicated a shot");

            tasks.start(timer, client::add, 0, 10000, () -> { calls[0]++; return false; });
            take(client).run();
            tasks.pollSingleShot();
            check(calls[0] == 2 && !tasks.pending() && client.isEmpty(), "frame duplicated a timer shot");

            tasks.start(timer, client::add, 0, 10000, () -> { calls[0]++; return false; });
            var cancelled = take(client);
            tasks.cancelAll();
            tasks.pollSingleShot();
            cancelled.run();
            check(calls[0] == 2 && !tasks.pending() && client.isEmpty(), "cancelled shot still ran");

            // A previous burst can still be playing when another request arrives.
            tasks.start(timer, client::add, 0, 10000, () -> { calls[0]++; return true; });
            tasks.start(timer, client::add, 0, 10000, () -> { calls[0]++; return false; });
            var first = take(client);
            var second = take(client);
            tasks.pollSingleShot();
            check(calls[0] == 2 && client.isEmpty(), "frame advanced overlapping bursts");
            first.run();
            second.run();
            check(calls[0] == 4 && tasks.pending(), "overlapping timers lost their steps");
            tasks.cancelAll();

            // A GunFireEvent listener drains the queue while the frame is firing.
            tasks.start(timer, client::add, 0, 10000, () -> {
                calls[0]++;
                var queued = client.poll();
                if (queued != null) queued.run();
                return false;
            });
            var wake = take(client);
            tasks.pollSingleShot();
            var frame = client.remove();
            client.add(wake);
            frame.run();
            check(calls[0] == 5 && !tasks.pending() && client.isEmpty(), "shot ran twice during a fire event");
        }
        System.out.println("ClientActionTasks tests passed");
    }
}
