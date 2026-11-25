package com.jyoti.sdm.concurrency.executors;

import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Demo {
    static String fetch(String what, long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        return what;
    }

    public static void main(String[] args) throws Exception {
        // 1. A properly configured pool: bounded queue + explicit rejection policy
        AtomicInteger n = new AtomicInteger();
        ThreadPoolExecutor pool = new ThreadPoolExecutor(
            4, 8,                                   // core, max threads
            30, TimeUnit.SECONDS,                    // idle threads above core die after 30s
            new ArrayBlockingQueue<>(100),           // BOUNDED queue: protects memory
            r -> new Thread(r, "order-worker-" + n.incrementAndGet()),   // named threads help debugging
            new ThreadPoolExecutor.CallerRunsPolicy()  // backpressure: caller runs the task when full
        );

        // 2. Future: submit and get the result later
        Future<String> f = pool.submit(() -> fetch("user profile", 50));
        System.out.println("future result = " + f.get(1, TimeUnit.SECONDS));

        // 3. invokeAll: run many, wait for all
        List<Future<String>> all = pool.invokeAll(List.of(() -> fetch("a", 20), () -> fetch("b", 30), () -> fetch("c", 10)));
        StringBuilder sb = new StringBuilder();
        for (Future<String> x : all) sb.append(x.get());
        System.out.println("invokeAll = " + sb);

        // 4. CompletableFuture: build async pipelines, run independent calls in parallel
        long t0 = System.currentTimeMillis();
        CompletableFuture<String> user = CompletableFuture.supplyAsync(() -> fetch("user", 100), pool);
        CompletableFuture<String> orders = CompletableFuture.supplyAsync(() -> fetch("orders", 100), pool);
        CompletableFuture<String> recs = CompletableFuture.supplyAsync(() -> fetch("recs", 100), pool)
            .completeOnTimeout("default-recs", 300, TimeUnit.MILLISECONDS)        // fallback if slow
            .exceptionally(ex -> "recs-unavailable");                             // fallback if failed
        String page = user.thenCombine(orders, (u, o) -> u + "+" + o).thenCombine(recs, (uo, r) -> uo + "+" + r).join();
        System.out.println("page = " + page + " built in ~" + (System.currentTimeMillis() - t0) + " ms (parallel, not 300)");

        // 5. Scheduled executor: periodic work
        ScheduledExecutorService sched = Executors.newSingleThreadScheduledExecutor();
        AtomicInteger ticks = new AtomicInteger();
        sched.scheduleAtFixedRate(() -> ticks.incrementAndGet(), 0, 20, TimeUnit.MILLISECONDS);
        Thread.sleep(110);
        sched.shutdownNow();
        System.out.println("scheduled ticks ~ " + ticks.get());

        // 6. Graceful shutdown: stop accepting, wait, then force
        pool.shutdown();
        if (!pool.awaitTermination(2, TimeUnit.SECONDS)) pool.shutdownNow();
        System.out.println("pool terminated = " + pool.isTerminated());

        // 7. Java 21+ has virtual threads: Executors.newVirtualThreadPerTaskExecutor(),
        //    ideal for blocking I/O heavy work. (This project targets Java 17, so not used here.)
        ExecutorService es = Executors.newCachedThreadPool();
        es.shutdown();
    }
}
