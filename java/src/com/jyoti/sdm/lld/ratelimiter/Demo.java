package com.jyoti.sdm.lld.ratelimiter;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class Demo {
    static final AtomicLong fakeNanos = new AtomicLong(0);
    static void advanceMs(long ms) { fakeNanos.addAndGet(ms * 1_000_000); }

    public static void main(String[] args) throws Exception {
        TimeSource t = fakeNanos::get;
        List<RateLimiter> limiters = List.of(
            new TokenBucketLimiter(5, 5, t), new LeakyBucketLimiter(5, 5, t), new FixedWindowLimiter(5, 1000, t),
            new SlidingWindowLogLimiter(5, 1000, t), new SlidingWindowCounterLimiter(5, 1000, t));

        System.out.println("Limit 5 per second. Pattern: 8 requests at t=900ms, 8 at t=1100ms, 8 at t=1500ms");
        for (RateLimiter rl : limiters) {
            fakeNanos.set(0);
            StringBuilder sb = new StringBuilder();
            for (long at : new long[]{900, 1100, 1500}) {
                fakeNanos.set(at * 1_000_000);
                int ok = 0;
                for (int i = 0; i < 8; i++) if (rl.allow("user-" + rl.name())) ok++;
                sb.append(" t=").append(at).append("ms:").append(ok).append("/8");
            }
            System.out.printf("  %-22s%s%n", rl.name(), sb);
        }
        System.out.println("  FixedWindow: 5 at 900ms + 5 at 1100ms = 10 requests within 200ms, double the limit,");
        System.out.println("  because the counter resets at the 1000ms boundary (the classic boundary burst bug).");
        System.out.println("  The other four never allow more than about 5 in any 1 second span.");

        // Thread safety: 1000 concurrent requests against a bucket of 100 with no refill time passing.
        fakeNanos.set(0);
        RateLimiter tb = new TokenBucketLimiter(100, 1, t);
        ExecutorService pool = Executors.newFixedThreadPool(16);
        AtomicInteger allowed = new AtomicInteger();
        CountDownLatch go = new CountDownLatch(1);
        for (int i = 0; i < 1000; i++) pool.submit(() -> { try { go.await(); if (tb.allow("hot-user")) allowed.incrementAndGet(); } catch (InterruptedException ignored) { } });
        go.countDown(); pool.shutdown(); pool.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("concurrent: allowed " + allowed.get() + " of 1000 (capacity 100)");
        if (allowed.get() != 100) throw new AssertionError("token bucket not thread-safe");
        System.out.println("different keys are independent: user-a " + tb.allow("user-a") + ", hot-user " + tb.allow("hot-user"));
    }
}
